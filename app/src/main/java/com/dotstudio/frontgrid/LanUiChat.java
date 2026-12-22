package com.dotstudio.frontgrid;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.List;

/** A real dialog over the current lobby, result, or GL match. Draft, IME focus, scroll
 * position and channel survive the room polling loop; a local dialog never pauses the host. */
final class LanUiChat {
    interface Send{void line(int audience,String text);}
    private final MainActivity a;private final LanUi ui;private final LanPeer peer;private final Send send;private final LanChatDraft model;
    private Dialog dialog;private EditText draft;private Button all,squad,submit;private TextView log,note;
    private ScrollView scroll;private int lastChannel=-2;private long last=-1;private int team=Integer.MIN_VALUE;
    LanUiChat(MainActivity a,LanUi ui,LanPeer peer,LanChatDraft model,Send send){this.a=a;this.ui=ui;this.peer=peer;this.model=model;this.send=send;}
    boolean open(){return dialog!=null&&dialog.isShowing();}
    void dismiss(){if(dialog!=null)dialog.dismiss();dialog=null;}
    void show(){
        dialog=new Dialog(a);dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout shell=ui.col();shell.setBackground(ui.shape(LanUi.PANEL,LanUi.RIM,8));ui.pad(shell,12,8);shell.setFocusableInTouchMode(true);shell.requestFocus();
        LinearLayout top=ui.row();ui.wide(top,ui.text("Чат комнаты",20,LanUi.PAPER,LanUi.HEAD),1);
        top.addView(ui.button("Закрыть","Закрыть чат",false,this::dismiss),ui.lp(-2,-2));shell.addView(top,ui.lp(-1,-2));ui.space(shell,3);
        LinearLayout channels=ui.row();
        all=ui.button("Общий","Общий чат",true,()->setTeam(false));
        squad=ui.button("Команда","Командный чат",false,()->setTeam(true));
        ui.pair(channels,all,squad);shell.addView(channels,ui.lp(-1,-2));ui.space(shell,3);
        note=ui.text("",11,LanUi.SOFT,LanUi.NORMAL);note.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);shell.addView(note,ui.lp(-1,-2));ui.space(shell,3);
        log=ui.text("",14,LanUi.PAPER,LanUi.NORMAL);log.setLineSpacing(ui.dp(3),1f);log.setTextIsSelectable(true);
        scroll=ui.scroll(log);scroll.setBackground(ui.shape(LanUi.DEEP,LanUi.RIM,5));ui.pad(scroll,8,6);
        shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));ui.space(shell,4);
        LinearLayout compose=ui.row();draft=new EditText(a);draft.setTextColor(LanUi.PAPER);draft.setHintTextColor(LanUi.SOFT);draft.setTextSize(15);
        draft.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);draft.setSingleLine(true);
        draft.setImeOptions(EditorInfo.IME_ACTION_SEND|EditorInfo.IME_FLAG_NO_EXTRACT_UI);draft.setSaveEnabled(false);draft.setHint("Сообщение…");draft.setContentDescription("Текст сообщения");
        draft.setFilters(new InputFilter[]{new InputFilter.LengthFilter(320)});draft.setBackground(ui.shape(LanUi.DEEP,LanUi.RIM,5));ui.pad(draft,8,5);draft.setMinimumHeight(ui.dp(42));
        draft.setOnEditorActionListener((t,id,event)->{if(id==EditorInfo.IME_ACTION_SEND||(event!=null&&event.getKeyCode()==KeyEvent.KEYCODE_ENTER&&event.getAction()==KeyEvent.ACTION_DOWN)){submit();return true;}return false;});
        draft.setText(model.text);draft.setSelection(draft.length());
        draft.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){model.text=s.toString();}
            public void afterTextChanged(android.text.Editable e){}
        });
        ui.wide(compose,draft,1);ui.space(compose,6);submit=ui.button("Отправить","Отправить сообщение",true,this::submit);compose.addView(submit,ui.lp(-2,-2));shell.addView(compose,ui.lp(-1,-2));
        dialog.setContentView(shell);dialog.setCanceledOnTouchOutside(true);
        Window w=dialog.getWindow();if(w!=null){w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
            w.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);}
        dialog.show();if(w!=null){
            int width=a.getResources().getDisplayMetrics().widthPixels;
            w.setLayout(Math.min(ui.dp(690),Math.round(width*.96f)),WindowManager.LayoutParams.MATCH_PARENT);
            w.setGravity(Gravity.CENTER);
        }
        refresh();
    }
    private void setTeam(boolean which){
        if(which&&team<0)return;
        model.select(which?team:-1);refresh();
    }
    private void submit(){
        LanChatDraft.Out out=model.begin(peer,android.os.SystemClock.elapsedRealtime());
        if(out!=null)send.line(out.audience,out.text);
        refresh();
    }
    void refresh(){
        if(!open())return;
        model.poll(peer,android.os.SystemClock.elapsedRealtime());
        if(!model.text.contentEquals(draft.getText())){draft.setText(model.text);draft.setSelection(draft.length());}
        int selected=LanChatDraft.myTeam(peer),audience=model.audience;
        if(team!=selected||lastChannel!=audience){team=selected;lastChannel=audience;last=-1;}
        boolean priv=audience>=0,stale=priv&&audience!=team;
        if(all.isSelected()==priv)ui.dress(all,!priv);
        if(squad.isSelected()!=(priv&&!stale))ui.dress(squad,priv&&!stale);
        LanUi.set(squad,team<0?"Команда":"Команда: "+LanScreens.teamName(team));
        ui.enable(all,!model.waiting());ui.enable(squad,team>=0&&!model.waiting());
        ui.enable(submit,peer.open()&&!model.waiting()&&!stale);
        List<LanChatLine> lines=peer.chat();long seq=lines.isEmpty()?0:lines.get(lines.size()-1).seq;
        if(seq!=last){
            boolean stick=last<0||!scroll.canScrollVertically(1);last=seq;
            StringBuilder b=new StringBuilder();for(LanChatLine l:lines){
                if(l.teamOnly!=priv||(priv&&(stale||l.team!=audience)))continue;
                if(b.length()>0)b.append('\n');b.append(LanRoomState.playerLabel(l.from,l.name)).append(l.from==peer.selfId()?" (вы): ":": ").append(l.text);
            }
            if(b.length()==0)b.append(priv?"В чате команды пока нет сообщений.":"В общем чате пока нет сообщений.");
            LanUi.set(log,b.toString());if(stick)scroll.post(()->{if(open())scroll.scrollTo(0,log.getHeight());});
        }
        LanUi.set(note,stale?LanChatDraft.stale():!model.hint.isEmpty()?model.hint:priv?"Видят только союзники: "+LanScreens.teamName(audience)+".":team<0?"Видят все игроки. Для командного чата сначала выберите сторону.":"Видят все игроки комнаты.");
    }
}
