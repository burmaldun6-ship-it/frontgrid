package com.dotstudio.frontgrid;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.PersistableBundle;
import android.os.SystemClock;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.io.Closeable;
import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.cert.X509Certificate;
import java.util.Locale;
import java.util.concurrent.*;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLSocket;

/** Android-only presentation/connection adapter. No LAN socket exists until the player selects
 * create/join. UI never blocks on Wi-Fi, DNS, a TLS handshake, the room loop or socket shutdown. */
final class LanScreens {
    private enum Page{OFF,ROLE,CREATE,JOIN,LOBBY,MATCH,RESULT,CLOSED_RESULT,LOST}
    private static final int DEFAULT_PORT=45800;
    private static final int NAME_TYPE=InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS;
    private static final int PWD_TYPE=InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS;
    final MainActivity a;final LanUi ui;
    private final Handler main=new Handler(Looper.getMainLooper());
    private Page page=Page.OFF;
    private Session session;
    private boolean host,busy;
    private TextView status,count,roster,roomMeta,readyHint;
    private Button submit,ready,start,red,blue,chatButton;
    private AlertDialog modal;
    private LanUiChat chat;
    private int map,mode,capture;
    private Button mapSelect,modeSelect,secSelect;
    private String previousRoster="",hostIp="",hostSecret="",hostDigest="";
    private int hostPort=0;
    private boolean openPassword;
    private long nextNetworkCheck;
    private LanPeer.Result shownResult;
    private LanRoomState shownRoom;private String shownError="";
    private final Runnable tick=new Runnable(){public void run(){poll();main.removeCallbacks(this);if(session!=null&&!session.dead)main.postDelayed(this,250);}};
    LanScreens(MainActivity a){this.a=a;ui=new LanUi(a);}

    /** One generation owns all transient and live resources. A late successful connect cannot
     * resurrect a room after Back, replacement, or Activity destruction. */
    private static Thread daemon(Runnable r,String name){Thread t=new Thread(r,name);t.setDaemon(true);return t;}
    private static void shut(Closeable c){if(c!=null)try{c.close();}catch(Exception ignored){}}
    private static class Session{
        final ExecutorService work=Executors.newSingleThreadExecutor(r->daemon(r,"Frontgrid-LAN-UI-worker"));
        final LanChatDraft draft=new LanChatDraft();
        volatile boolean dead,checking;
        volatile LanPeer p;volatile LanHub h;volatile LanWifi wifi;volatile String netError="";
        private Closeable pending;
        void run(Runnable task){
            if(dead)return;try{work.execute(()->{if(!dead)task.run();});}catch(RejectedExecutionException ignored){}
        }
        void hold(Closeable c)throws IOException{
            synchronized(this){if(!dead){pending=c;return;}}
            shut(c);throw new IOException("Подключение отменено.");
        }
        synchronized void release(Closeable c){if(c==pending)pending=null;}
        boolean install(LanPeer peer,LanHub hub){
            synchronized(this){if(!dead){pending=null;p=peer;h=hub;return true;}}
            if(hub!=null)hub.close();if(peer!=null)peer.close();return false;
        }
        void stop(){
            final Closeable raw;final LanPeer pp;final LanHub hh;
            synchronized(this){if(dead)return;dead=true;raw=pending;pending=null;pp=p;hh=h;}
            work.shutdownNow();
            daemon(()->{shut(raw);if(hh!=null)hh.close();if(pp!=null)pp.close();},"Frontgrid-LAN-close").start();
        }
    }
    private boolean current(Session j){return j!=null&&j==session&&!j.dead&&!a.isFinishing()&&!a.isDestroyed();}
    private void post(Session j,Runnable r){main.post(()->{if(current(j))r.run();});}
    private void loop(){main.removeCallbacks(tick);if(session!=null)main.post(tick);}
    private Session fresh(){drop();session=new Session();nextNetworkCheck=0;return session;}
    private void drop(){main.removeCallbacks(tick);Session j=session;session=null;if(j!=null)j.stop();}
    private void clearSecrets(){hostSecret="";hostDigest="";hostIp="";hostPort=0;openPassword=false;}
    private void dismiss(){
        if(chat!=null){LanUiChat c=chat;chat=null;c.dismiss();}
        if(modal!=null){AlertDialog d=modal;modal=null;d.dismiss();}
    }
    void close(){page=Page.OFF;dismiss();drop();clearSecrets();releaseForm();busy=false;shownResult=null;shownRoom=null;}
    private void releaseForm(){submit=null;mapSelect=null;modeSelect=null;secSelect=null;status=null;}
    private void hideKeyboard(){View v=a.getCurrentFocus();if(v!=null){InputMethodManager im=(InputMethodManager)a.getSystemService(Context.INPUT_METHOD_SERVICE);if(im!=null)im.hideSoftInputFromWindow(v.getWindowToken(),0);v.clearFocus();}}
    private void dialog(AlertDialog d){if(modal!=null)modal.dismiss();modal=d;d.setOnDismissListener(x->{if(modal==d)modal=null;});d.show();}
    void open(){
        close();page=Page.ROLE;host=false;
        LinearLayout l=ui.panel("01  /  СОЗДАТЕЛЬ","Создать комнату");
        l.addView(ui.label("Ваш телефон ведёт матч. Создайте комнату и передайте друзьям IP, порт и пароль."));ui.space(l,12);
        l.addView(ui.button("Создать комнату","Создать комнату LAN",true,()->setup(true)),ui.lp(-1,-2));
        LinearLayout r=ui.panel("02  /  ГОСТЬ","Войти по адресу");
        r.addView(ui.label("Уже есть хост? Введите адрес с его экрана. Интернет и аккаунт не нужны."));ui.space(r,12);
        r.addView(ui.button("Подключиться","Подключиться к комнате LAN",false,()->setup(false)),ui.lp(-1,-2));
        LinearLayout foot=ui.footer();foot.addView(ui.small("ОДНА WI-FI СЕТЬ   /   2–4 ИГРОКА   /   БЕЗ БОТОВ"));
        ui.frame("Локальная игра","ФРОНТ: СЕКТОР   /   LAN",()->back(),ui.panes(l,r),foot);
    }
    boolean back(){
        if(chat!=null&&chat.open()){chat.dismiss();chat=null;return true;}
        if(modal!=null&&modal.isShowing()){modal.cancel();return true;}
        switch(page){
            case OFF:return false;
            case ROLE:case LOST:case CLOSED_RESULT:close();a.returnFromLan();return true;
            case CREATE:case JOIN:hideKeyboard();open();return true;
            case RESULT:closeResults();return true;
            case MATCH:return false; // The Activity owns its match overlay.
            default:confirmExit();return true;
        }
    }
    private void confirmExit(){
        AlertDialog d=new AlertDialog.Builder(a).setTitle(host?"Закрыть комнату?":"Покинуть комнату?")
            .setMessage(host?"Все участники отключатся.":"Вы выйдете из этой локальной игры.")
            .setNegativeButton("Остаться",null).setPositiveButton(host?"Закрыть комнату":"Выйти",(x,w)->{close();a.returnFromLan();}).create();dialog(d);
    }
    private String savedName(boolean h){
        return a.getSharedPreferences("frontgrid_lan_profile",Context.MODE_PRIVATE).getString(h?"hostNick":"guestNick",h?"Хост":"Гость");
    }
    private void saveName(String n){a.getSharedPreferences("frontgrid_lan_profile",Context.MODE_PRIVATE).edit().putString(host?"hostNick":"guestNick",n).apply();}
    private void setup(boolean h){
        dismiss();drop();clearSecrets();host=h;page=h?Page.CREATE:Page.JOIN;busy=false;
        map=ArenaSelection.clamp(a.settings.mapIndex);mode=MatchMode.clamp(a.settings.mode);capture=MatchMode.clampFlagSeconds(a.settings.flagSeconds);
        LinearLayout l=ui.panel(h?"СЕРВЕР  /  01":"ГОСТЬ  /  01",h?"Ваша комната":"Ваш игрок"),r=ui.panel(h?"ПРАВИЛА  /  02":"АДРЕС  /  02",h?"Параметры матча":"Данные хоста");
        EditText nick=ui.field(l,"Ник в комнате","Ник игрока","Как вас видят друзья",savedName(h),NAME_TYPE,48);ui.space(l,7);
        EditText pass=ui.field(l,"Пароль комнаты","Пароль комнаты",h?"Задайте пароль":"Если задан хостом","",PWD_TYPE,128);
        final CheckBox noPass;
        final EditText ip,port;
        if(h){
            noPass=new CheckBox(a);noPass.setText("Открыть без пароля");noPass.setTextColor(LanUi.SOFT);noPass.setTextSize(13);noPass.setContentDescription("Открытая комната без пароля");noPass.setChecked(false);
            noPass.setOnCheckedChangeListener((b,on)->{pass.setEnabled(!on);pass.setAlpha(on?.45f:1f);});
            l.addView(noPass,ui.lp(-1,-2));ip=null;port=null;
            mapSelect=ui.button("","Выбрать карту LAN",false,()->choice(true));r.addView(mapSelect,ui.lp(-1,-2));ui.space(r,5);
            modeSelect=ui.button("","Выбрать режим LAN",false,()->choice(false));r.addView(modeSelect,ui.lp(-1,-2));ui.space(r,5);
            secSelect=ui.button("","Время захвата флага",false,this::chooseSeconds);r.addView(secSelect,ui.lp(-1,-2));ruleText();
        }else{
            noPass=null;ui.space(l,8);l.addView(ui.label("Сначала сверим код хоста. До подтверждения пароль не отправляется."));
            ip=ui.field(r,"IPv4","IP хоста","Например, 192.168.1.23","",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL,15);
            // Number-with-decimal keyboards may suppress a second dot. Numeric punctuation from
            // this explicit IPv4 key listener accepts all three separators on supported IMEs.
            ip.setKeyListener(android.text.method.DigitsKeyListener.getInstance("0123456789."));ip.setRawInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
            ui.space(r,7);port=ui.field(r,"Порт","Порт хоста","С экрана создателя",""+DEFAULT_PORT,InputType.TYPE_CLASS_NUMBER,5);
        }
        LinearLayout foot=ui.footer();status=ui.label(h?"Закрыта паролем по умолчанию.":"Для входа нужен IP в вашей сети Wi-Fi.");
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);ui.wide(foot,status,1);ui.space(foot,8);
        submit=ui.button(h?"Создать сервер":"Сверить хост",h?"Запустить сервер LAN":"Сверить хост LAN",true,()->{
            if(busy)return;String n=nick.getText().toString().trim(),pw=pass.getText().toString();
            if(n.isEmpty()||n.codePointCount(0,n.length())>24){hint("Ник: от 1 до 24 символов.");nick.requestFocus();return;}
            boolean opened=h&&noPass.isChecked();
            if(!opened&&((h&&pw.trim().isEmpty())||pw.getBytes(StandardCharsets.UTF_8).length>128)){
                hint(pw.trim().isEmpty()?"Введите пароль или явно выберите «Открыть без пароля».":"Пароль слишком длинный (не более 128 байт).");pass.requestFocus();return;}
            if(h){hideKeyboard();beginHost(n,noPass.isChecked()?null:pw);}
            else{
                Inet4Address addr;int p;
                try{addr=LanWifi.parse(ip.getText().toString());}catch(IOException ex){hint(ex.getMessage());ip.requestFocus();return;}
                try{p=Integer.parseInt(port.getText().toString());if(p<1||p>65535)throw new NumberFormatException();}
                catch(NumberFormatException ex){hint("Порт должен быть от 1 до 65535.");port.requestFocus();return;}
                hideKeyboard();beginProbe(addr,p,n,pw);
            }
        });
        foot.addView(submit,ui.lp(-2,-2));
        ui.frame(h?"Новая комната":"Подключение","ЛОКАЛЬНАЯ ИГРА",()->back(),ui.panes(l,r),foot);
    }
    private void ruleText(){LanUi.set(mapSelect,"Карта: "+ArenaSelection.at(map).name);LanUi.set(modeSelect,"Режим: "+MatchMode.title(mode));LanUi.set(secSelect,"Захват: "+capture+" с");secSelect.setVisibility(mode==MatchMode.FLAG?View.VISIBLE:View.GONE);}
    private void choice(boolean isMap){
        if(busy)return;
        String[] options=isMap?MapData.NAMES:MatchPresentation.NAMES;
        dialog(new AlertDialog.Builder(a).setTitle(isMap?"Карта LAN":"Режим LAN").setSingleChoiceItems(options,isMap?map:mode,(x,k)->{
            if(isMap)map=k;else mode=k;ruleText();x.dismiss();
        }).setNegativeButton("Отмена",null).create());
    }
    private void chooseSeconds(){
        if(busy)return;NumberPicker pick=new NumberPicker(a);pick.setMinValue(MatchMode.MIN_FLAG_SECONDS);pick.setMaxValue(MatchMode.MAX_FLAG_SECONDS);pick.setValue(capture);pick.setWrapSelectorWheel(false);pick.setContentDescription("Время захвата в секундах");
        dialog(new AlertDialog.Builder(a).setTitle("Время захвата, с").setView(pick).setNegativeButton("Отмена",null).setPositiveButton("Применить",(x,w)->{capture=pick.getValue();ruleText();}).create());
    }
    private void hint(String s){LanUi.set(status,s);status.setTextColor(LanUi.GOLD);}
    private void working(boolean b,String s){busy=b;ui.enable(submit,!b);LanUi.set(status,s);status.setTextColor(b?LanUi.MINT:LanUi.GOLD);}
    static String explain(Exception e,boolean hosting,boolean joinMayHaveWritten){
        if(e instanceof SocketTimeoutException)return "Хост не ответил. Проверьте IP, порт и доступ между устройствами в этой Wi-Fi сети.";
        if(e instanceof ConnectException||e instanceof NoRouteToHostException)return "Не удалось связаться с хостом. Проверьте IP, порт и что оба устройства в одной сети Wi-Fi.";
        if(e instanceof SSLException||e instanceof GeneralSecurityException)return hosting?"Не удалось открыть защищённый сервер. Проверьте дату устройства.":joinMayHaveWritten?"Защищённое соединение прервано во время входа. Подтверждение от хоста не получено.":"Не удалось проверить TLS хоста. Пароль не отправлен. Проверьте код и часы обоих устройств.";
        if(e instanceof SecurityException)return "Android запретил доступ к локальной сети.";
        String m=e.getMessage();
        if(m!=null&&m.matches("(?s).*[А-Яа-яЁё].*"))return m;
        return hosting?"Не удалось запустить локальный сервер. Проверьте Wi-Fi.":"Соединение с хостом прервано. Проверьте сеть и данные входа.";
    }
    private void fail(Session j,Exception e,boolean hosting){fail(j,e,hosting,false);}
    private void fail(Session j,Exception e,boolean hosting,boolean mayHaveWritten){post(j,()->{drop();working(false,explain(e,hosting,mayHaveWritten));});}
    private void beginHost(String nick,String password){
        Session j=fresh();final int arena=map,rules=mode,seconds=capture;
        working(true,"Запускается локальный сервер…");
        j.run(()->{
            SSLServerSocket listener=null;LanHub hub=null;boolean accepted=false;
            try{
                LanWifi w=LanWifi.pick(a,null);j.wifi=w;
                LanTls.Identity id=LanTls.host();String digest=LanTls.fingerprint(id.cert);
                try{listener=id.listen(w,DEFAULT_PORT);}catch(BindException used){listener=id.listen(w,0);}
                int actualPort=listener.getLocalPort();j.hold(listener);
                hub=new LanHub(listener,password,arena,rules,seconds,nick,w::admit);
                LanPeer p=hub.hostPeer();if(p==null||!p.open())throw new IOException("Сервер не подтвердил запуск.");
                accepted=j.install(p,hub);if(!accepted)return;
                post(j,()->{
                    busy=false;hostIp=w.ip.getHostAddress();hostPort=actualPort;hostSecret=password==null?"":password;openPassword=password==null;hostDigest=digest;
                    saveName(nick);showLobby();loop();
                });
            }catch(Exception e){fail(j,e,true);}
            finally{if(!accepted){if(hub!=null)hub.close();shut(listener);}j.release(listener);}
        });
    }
    private void beginProbe(Inet4Address ip,int port,String nick,String pw){
        Session j=fresh();working(true,"Получаем код устройства. Пароль пока не отправлен…");
        j.run(()->{
            Socket raw=null;
            try{
                LanWifi w=LanWifi.pick(a,ip);j.wifi=w;raw=w.connect(ip,port);j.hold(raw);
                X509Certificate offered=LanTls.probe(raw);String digest=LanTls.fingerprint(offered);
                post(j,()->confirmHost(j,w,ip,port,nick,pw,offered,digest));
            }catch(Exception e){fail(j,e,false);}finally{shut(raw);j.release(raw);}
        });
    }
    private void confirmHost(Session j,LanWifi wifi,Inet4Address ip,int port,String nick,String pw,X509Certificate cert,String digest){
        if(page!=Page.JOIN)return;
        LinearLayout p=ui.col();ui.pad(p,20,7);
        p.addView(ui.label("Сравните этот код с кодом на экране создателя. Не совпал хотя бы один знак? Отмените вход."));
        ui.space(p,6);TextView code=ui.text(LanTls.display(digest,false),20,LanUi.MINT,LanUi.MONO);code.setContentDescription("Код хоста: "+code.getText());p.addView(code);
        ui.space(p,4);TextView full=ui.text("SHA-256\n"+LanTls.display(digest,true),12,LanUi.SOFT,LanUi.MONO);full.setTextIsSelectable(true);full.setVisibility(View.GONE);
        Button more=ui.button("Полный отпечаток","Показать полный отпечаток хоста",false,()->full.setVisibility(full.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE));p.addView(more,ui.lp(-2,-2));p.addView(full);
        AlertDialog d=new AlertDialog.Builder(a).setTitle("Сверьте код хоста").setView(ui.scroll(p))
            .setNegativeButton("Отмена",(x,k)->cancelProbe(j)).setPositiveButton("Коды совпадают",(x,k)->{
                if(current(j)){working(true,"Открывается подтверждённое соединение…");finishJoin(j,wifi,ip,port,nick,pw,cert,digest);}
            }).create();d.setOnCancelListener(x->cancelProbe(j));dialog(d);
    }
    private void cancelProbe(Session j){if(current(j)){drop();working(false,"Вход отменён. Пароль не отправлен.");}}
    private void finishJoin(Session j,LanWifi wifi,Inet4Address ip,int port,String nick,String pw,X509Certificate cert,String digest){
        j.run(()->{
            Socket raw=null;SSLSocket secure=null;boolean accepted=false,joinMayHaveWritten=false;
            try{
                raw=wifi.connect(ip,port);j.hold(raw);secure=LanTls.approved(raw,cert);j.hold(secure);
                if(j.dead)throw new IOException("Вход отменён.");
                joinMayHaveWritten=true;
                LanPeer p=LanPeer.join(secure,nick,pw);
                if(p==null||!p.open())throw new IOException(p==null?"Хост не подтвердил вход.":p.error());
                accepted=j.install(p,null);if(!accepted)return;
                post(j,()->{busy=false;hostIp=ip.getHostAddress();hostPort=port;hostDigest=digest;saveName(nick);showLobby();loop();});
            }catch(Exception e){fail(j,e,false,joinMayHaveWritten);}
            finally{if(!accepted){shut(secure);shut(raw);}j.release(secure);j.release(raw);}
        });
    }
    static String teamName(int team){return team==0?"Красные":team==1?"Синие":"Без команды";}
    private static LanRoomState.Member self(LanPeer p,LanRoomState r){if(r!=null)for(LanRoomState.Member m:r.members)if(m.id==p.selfId())return m;return null;}
    private String lostReason(Session j){
        if(j!=null&&!j.netError.isEmpty())return j.netError;
        if(j!=null&&j.p!=null){String msg=j.p.error();if(msg!=null&&!msg.isEmpty())return msg;}
        return "Связь с хостом потеряна. Комната больше недоступна.";
    }
    /** Call on the terminal peer, before dropping the session. A previous generation is not
     * the outcome of an interrupted rematch. The final SNAP may precede ROOM.finished. */
    static LanPeer.Result resultAtDisconnect(LanPeer p){
        if(p==null)return null;
        LanRoomState r=p.room();LanPeer.Result last=p.lastResult();
        return r!=null&&last!=null&&last.generation==r.round&&last.snap.finished?last:null;
    }
    private void lost(String msg){
        if(page==Page.LOST||page==Page.CLOSED_RESULT||page==Page.OFF)return;
        LanPeer p=session==null?null:session.p;LanPeer.Result last=resultAtDisconnect(p);
        int own=p==null?0:p.selfId();
        if(page==Page.MATCH)a.leaveLanMatchView();dismiss();drop();clearSecrets();releaseForm();shownRoom=null;shownResult=last;
        if(last!=null){
            page=Page.CLOSED_RESULT;drawResult(last,own,null);return;
        }
        page=Page.LOST;
        LinearLayout l=ui.panel("СОЕДИНЕНИЕ  /  ЗАКРЫТО","Вы вне комнаты");l.addView(ui.label(msg));
        LinearLayout r=ui.panel("ДАЛЬШЕ","Локальная игра");r.addView(ui.label("Новый сервер можно создать здесь. Для повторного входа возьмите актуальные данные у хоста."));ui.space(r,8);
        r.addView(ui.button("К выбору комнаты","К выбору комнаты",true,this::open),ui.lp(-1,-2));ui.space(r,5);
        r.addView(ui.button("В главное меню","В главное меню",false,()->{close();a.returnFromLan();}),ui.lp(-1,-2));
        ui.frame("Соединение завершено","LAN   /   ОТКЛЮЧЕНО",()->back(),ui.panes(l,r),null);
    }
    private void poll(){
        Session j=session;if(!current(j)||j.p==null)return;LanPeer p=j.p;
        if(!p.open()){lost(lostReason(j));return;}
        long now=SystemClock.elapsedRealtime();
        if(j.wifi!=null&&now>=nextNetworkCheck&&!j.checking){
            nextNetworkCheck=now+1800;j.checking=true;
            j.run(()->{try{
                if(!j.wifi.present()&&!j.dead){
                    j.netError="Связь с этой сетью Wi-Fi потеряна. Подключитесь к ней снова.";
                    if(j.h!=null)j.h.close();if(j.p!=null)j.p.close();
                }
            }finally{j.checking=false;}});
        }
        LanRoomState r=p.room();
        if(r==null)return;
        if((page==Page.LOBBY||page==Page.MATCH)&&p.pendingResult()!=null){showResults(p);return;}
        if(page==Page.LOBBY){
            if(r.playing&&p.snap()!=null){
                dismiss();page=Page.MATCH;shownResult=null;a.openLanMatch(p);return;
            }
            refreshLobby(p,r);
        }else if(page==Page.RESULT&&shownResult!=null&&r.playing&&r.round!=shownResult.generation&&p.snap()!=null){
            // A ready player reopened an old scoreboard just before the host started a rematch.
            p.acknowledgeResult(shownResult.generation);showLobby();return;
        }
        if(chat!=null){if(chat.open())chat.refresh();else chat=null;}
    }
    void showLobby(){
        Session j=session;if(page==Page.OFF)return;
        if(j==null||j.p==null||!j.p.open()){lost(lostReason(j));return;}
        if(j.p.pendingResult()!=null){showResults(j.p);return;}
        if(page==Page.MATCH)a.leaveLanMatchView();dismiss();releaseForm();page=Page.LOBBY;shownResult=null;shownRoom=null;shownError="";previousRoster="";
        LanPeer p=j.p;
        LinearLayout l=ui.panel(host?"СЕРВЕР  /  ПРИГЛАШЕНИЕ":"СЕРВЕР  /  СОЕДИНЕНИЕ",host?"Данные комнаты":"Вы подключены");
        credit(l,"IP",hostIp,"Скопировать IP",false);
        credit(l,"Порт",Integer.toString(hostPort),"Скопировать порт",false);
        if(host)credit(l,"Пароль",openPassword?"Без пароля":hostSecret,"Скопировать пароль",true);
        ui.space(l,5);
        if(!hostDigest.isEmpty()){
            l.addView(ui.text("Код хоста",12,LanUi.SOFT,LanUi.HEAD));TextView c=ui.text(LanTls.display(hostDigest,false),17,LanUi.MINT,LanUi.MONO);
            c.setContentDescription("Код хоста: "+c.getText());l.addView(c);ui.space(l,4);
            l.addView(ui.button("Полный отпечаток","Показать полный отпечаток хоста",false,()->dialog(new AlertDialog.Builder(a).setTitle("Отпечаток хоста · SHA-256").setMessage(LanTls.display(hostDigest,true))
                .setNegativeButton("Закрыть",null).setPositiveButton("Копировать",(x,k)->copy("Отпечаток",hostDigest,false)).create())),ui.lp(-1,-2));
        }
        if(p.lastResult()!=null){ui.space(l,5);l.addView(ui.button("Итоги прошлого матча","Итоги прошлого матча",false,()->showResults(p)),ui.lp(-1,-2));}
        ui.space(l,6);l.addView(ui.button(host?"Закрыть комнату":"Покинуть комнату",host?"Закрыть комнату LAN":"Покинуть комнату LAN",false,this::confirmExit),ui.lp(-1,-2));
        LinearLayout r=ui.panel("СОСТАВ  /  БЕЗ БОТОВ",null);
        count=ui.text("Участники",20,LanUi.PAPER,LanUi.HEAD);r.addView(count);
        roomMeta=ui.label("");r.addView(roomMeta);ui.space(r,5);ui.border(r);ui.space(r,4);
        roster=ui.text("",13,LanUi.PAPER,LanUi.NORMAL);roster.setLineSpacing(ui.dp(2),1);r.addView(roster,ui.lp(-1,-2));ui.space(r,7);
        LinearLayout teamRow=ui.row();
        red=ui.button("Красные","Выбрать красную команду",false,()->action(()->p.team(0)));
        blue=ui.button("Синие","Выбрать синюю команду",false,()->action(()->p.team(1)));
        ui.pair(teamRow,red,blue);r.addView(teamRow,ui.lp(-1,-2));ui.space(r,5);
        readyHint=ui.label("");readyHint.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);r.addView(readyHint,ui.lp(-1,-2));
        LinearLayout foot=ui.footer();status=null;
        chatButton=ui.button("Чат","Чат комнаты",false,()->showChat(p));ui.wide(foot,chatButton,.7f);ui.space(foot,6);
        ready=ui.button("Готов","Готовность игрока",false,()->{
            LanRoomState.Member me=self(p,p.room());if(me!=null&&me.team>=0)action(()->p.ready(!me.ready));
        });ui.wide(foot,ready,1);
        start=null;if(host){ui.space(foot,6);start=ui.button("Начать матч","Начать LAN-матч",true,()->{LanRoomState state=p.room();if(state!=null&&state.finished)action(p::returnLobby);else action(p::start);});ui.wide(foot,start,1.15f);}
        ui.frame("Лобби","LAN   /   "+(host?"ХОСТ":"ГОСТЬ"),()->back(),ui.panes(l,r),foot);
        if(p.room()!=null)refreshLobby(p,p.room());loop();
    }
    private void credit(LinearLayout l,String key,String value,String desc,boolean secret){
        LinearLayout row=ui.row(),names=ui.col();names.addView(ui.text(key,11,LanUi.SOFT,LanUi.HEAD));
        TextView v=ui.text(value,16,LanUi.PAPER,LanUi.MONO);v.setContentDescription(key+": "+value);names.addView(v,ui.lp(-1,-2));ui.wide(row,names,1);ui.space(row,4);
        Button b=ui.button("Копия",desc,false,()->copy(key,value,secret));if(secret&&openPassword)ui.enable(b,false);
        row.addView(b,ui.lp(-2,-2));l.addView(row,ui.lp(-1,-2));ui.space(l,2);
    }
    private void copy(String label,String s,boolean sensitive){
        ClipboardManager cb=(ClipboardManager)a.getSystemService(Context.CLIPBOARD_SERVICE);
        if(cb==null)return;ClipData clip=ClipData.newPlainText(label,s);
        if(sensitive){PersistableBundle meta=new PersistableBundle();meta.putBoolean("android.content.extra.IS_SENSITIVE",true);clip.getDescription().setExtras(meta);}
        cb.setPrimaryClip(clip);Toast.makeText(a,label+": скопировано",Toast.LENGTH_SHORT).show();
    }
    private void refreshLobby(LanPeer p,LanRoomState r){
        String err=p.error();if(shownRoom==r&&shownError.equals(err))return;shownRoom=r;shownError=err==null?"":err;
        LanRoomState.Member me=self(p,r);int team=me==null?-1:me.team;boolean isReady=me!=null&&me.ready;
        int connected=0;boolean hasRed=false,hasBlue=false,allReady=true;StringBuilder b=new StringBuilder();
        for(LanRoomState.Member m:r.members){if(!m.connected)continue;connected++;
            if(m.team==0)hasRed=true;if(m.team==1)hasBlue=true;if(!m.ready)allReady=false;
            if(b.length()>0)b.append('\n');
            b.append(LanRoomState.playerLabel(m.id,m.name));if(m.id==p.selfId())b.append("  (вы)");if(m.id==1)b.append("  · хост");
            b.append("   /   ").append(teamName(m.team)).append("   /   ").append(m.ready?"готов":"не готов");
        }
        String v=b.toString();if(!v.equals(previousRoster)){LanUi.set(roster,v);previousRoster=v;}
        LanUi.set(count,"Участники: "+connected+" / 4");LanUi.set(roomMeta,ArenaSelection.at(r.map).name+"   ·   "+MatchMode.title(r.mode)+(r.mode==MatchMode.FLAG?"   ·   "+r.capture+" с":""));
        if(red.isSelected()!=(team==0))ui.dress(red,team==0);if(blue.isSelected()!=(team==1))ui.dress(blue,team==1);
        if(ready.isSelected()!=isReady)ui.dress(ready,isReady);
        boolean waiting=!r.playing&&!r.finished;ui.enable(red,waiting);ui.enable(blue,waiting);
        LanUi.set(ready,isReady?"Снять готовность":"Готов");ui.enable(ready,waiting&&team!=-1);
        if(start!=null){
            LanUi.set(start,r.finished?"Новый матч":"Начать матч");ui.enable(start,r.finished||r.canStart());
        }
        String guidance=err!=null&&!err.isEmpty()?err:r.finished?"Матч окончен. Ожидаем, когда хост откроет следующий матч.":
            team<0?"Выберите команду, затем нажмите «Готов».":!hasRed||!hasBlue?"Ждём игрока из другой команды.":!allReady?"Ожидаем готовности всех участников.":host?"Все готовы. Можно начинать.":"Все готовы. Матч запустит хост.";
        LanUi.set(readyHint,guidance);
    }
    private void action(Runnable fn){
        Session j=session;if(j==null||j.p==null||!j.p.open())return;
        j.run(()->{if(j.p.open()){j.p.clearError();fn.run();}});
    }
    void showChat(LanPeer p){
        if(session==null||session.p!=p||!p.open()||a.isFinishing()||a.isDestroyed()||(chat!=null&&chat.open()))return;
        LanUiChat c=new LanUiChat(a,ui,p,session.draft,(audience,text)->action(()->p.sayTo(audience,text)));chat=c;c.show();
    }
    private void closeResults(){
        Session j=session;if(j==null||j.p==null||shownResult==null)return;
        j.p.acknowledgeResult(shownResult.generation);showLobby();
    }
    private static String kd(int k,int d){return d==0?k>0?"∞":"—":String.format(new Locale("ru"),"%.2f",k/(double)d);}
    private void scoreRow(LinearLayout list,String name,String kills,String damage,String deaths,String ratio,boolean header){
        LinearLayout line=ui.row();ui.pad(line,6,header?4:6);int color=header?LanUi.SOFT:LanUi.PAPER;int sz=header?12:14;
        float[] weights={2.2f,1f,1f,1f,.85f};String[] cells={name,kills,damage,deaths,ratio};
        for(int i=0;i<cells.length;i++){TextView t=ui.text(cells[i],sz,color,header?LanUi.HEAD:i>0?LanUi.MONO:LanUi.NORMAL);if(i>0)t.setGravity(Gravity.CENTER);ui.wide(line,t,weights[i]);}
        list.addView(line,ui.lp(-1,-2));ui.border(list);
    }
    void showResults(LanPeer p){
        if(session==null||p!=session.p||page==Page.OFF||page==Page.LOST)return;
        if(!p.open()){lost(lostReason(session));return;}
        LanPeer.Result result=p.lastResult();
        if(result==null){showLobby();return;}
        if(page==Page.RESULT&&shownResult==result)return;
        if(page==Page.MATCH)a.leaveLanMatchView();dismiss();page=Page.RESULT;shownResult=result;
        drawResult(result,p.selfId(),p);
    }
    private void drawResult(LanPeer.Result result,int own,LanPeer p){
        LanArena.Snap snap=result.snap;LanRoomState room=p==null?null:p.room();
        LinearLayout list=ui.col();ui.pad(list,12,8);
        if(p==null){list.addView(ui.text("Комната закрыта",19,LanUi.GOLD,LanUi.HEAD));
            list.addView(ui.label("Показаны уже полученные итоги матча №"+result.generation+". Можно дочитать без соединения."));ui.space(list,6);}
        {
            String winner=snap.winner<0?"Ничья":snap.winner==0?"Победили красные":"Победили синие";
            list.addView(ui.small("ИТОГ   /   РАУНД "+snap.round));ui.space(list,3);
            list.addView(ui.text(winner+"    "+snap.redScore+" : "+snap.blueScore,23,LanUi.PAPER,LanUi.HEAD));
            if(snap.reason!=null&&!snap.reason.isEmpty())list.addView(ui.label(snap.reason));ui.space(list,6);
            scoreRow(list,"Игрок","Убийства","Урон","Смерти","K/D",true);
            for(int t=0;t<=1;t++){
                TextView label=ui.text(teamName(t),12,t==0?LanUi.RED:LanUi.BLUE,LanUi.HEAD);ui.pad(label,6,4);list.addView(label,ui.lp(-1,-2));
                for(LanArena.Actor who:snap.actors)if(who.team==t){
                    scoreRow(list,LanRoomState.playerLabel(who.id,who.name)+(who.id==own?" (вы)":"")+(who.connected?"":" · вышел"),""+who.kills,""+who.damage,""+who.deaths,kd(who.kills,who.deaths),false);
                }
            }
        }
        LinearLayout foot=ui.footer();
        if(p==null){
            ui.wide(foot,ui.button("В главное меню","Закрыть итоги завершённой комнаты",true,()->{close();a.returnFromLan();}),1);
            ui.frame("Результаты матча","LAN   /   КОМНАТА ЗАКРЫТА",()->back(),ui.scroll(list),foot);
            return; // Local, read-only view: no polling, chat, credentials or socket references.
        }
        Button leave=ui.button(host?"Закрыть комнату":"Выйти",host?"Закрыть комнату LAN":"Покинуть комнату LAN",false,this::confirmExit);ui.wide(foot,leave,1);
        ui.space(foot,6);ui.wide(foot,ui.button("Чат","Чат результатов",false,()->showChat(p)),.75f);
        ui.space(foot,6);
        if(host&&room!=null&&room.finished&&room.round==result.generation){
            ui.wide(foot,ui.button("Вернуться в лобби","Вернуть всех в лобби",true,()->{action(p::returnLobby);closeResults();}),1.3f);
        }else ui.wide(foot,ui.button("В лобби","Закрыть результаты матча",true,this::closeResults),1.15f);
        ui.frame("Результаты матча","LAN   /   СТАТИСТИКА",()->back(),ui.scroll(list),foot);loop();
    }
}
