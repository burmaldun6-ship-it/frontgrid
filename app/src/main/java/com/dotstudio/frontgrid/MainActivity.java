package com.dotstudio.frontgrid;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import java.util.Locale;
import java.util.function.IntConsumer;

public final class MainActivity extends Activity {
    private static final int BG=0xff0a1119, PANEL=0xff111e2a, PANEL2=0xff162735, LINE=0xff345060;
    private static final int TEXT=0xffeef3f1, MUTED=0xffa6bbbf, MINT=0xff8fe4cf, AMBER=0xffffc369, RUST=0xfff59385;
    private static final Typeface MONO=Typeface.create("monospace", Typeface.BOLD);
    private static final Typeface BOLD=Typeface.create("sans-serif-condensed",Typeface.BOLD);
    private static final Typeface NORMAL=Typeface.create("sans-serif",Typeface.NORMAL);

    public Settings settings;
    private Game game;
    private LanScreens lanScreens;
    private LanMatch lanMatch;
    private FrameLayout gameFrame, overlay;
    private String screen="home";
    private boolean paused, resultOpen, inForeground, shopFromPause, shopArmorTab=true;
    private static final String[] DIFFICULTY_HINTS={
        "Реже атакуют и идут к цели открыто. Подходит для знакомства с аренами.",
        "Меняют путь, когда видят противника, и ищут безопасные позиции.",
        "Делятся замеченными позициями, заходят с разных сторон и отходят в укрытия.",
        "Быстрее реагируют на видимый контакт. Раньше помогают у цели и чаще используют Туман.",
        "Ещё быстрее реагируют, раньше меняют маршрут и подключаются к общей цели."
    };
    private static final String[] ORB_NAMES={"Импульс","Туман"};
    private static final String[] ORB_HELP={"Разряжается и наносит урон рядом.","Создаёт временную завесу и закрывает обзор."};
    private TextView qualityIndicator, manualIndicator, profileNumbers;
    private TextView[] presetButtons;
    private float d;
    private int mainPad, arsenalScrollY, arsenalGroup, arsenalPreview;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON|WindowManager.LayoutParams.FLAG_FULLSCREEN);
        d=getResources().getDisplayMetrics().density;
        mainPad=getResources().getConfiguration().screenWidthDp>=760?22:14;
        settings=new Settings(this);
        hideBars();
        showHome();
    }

    private void hideBars(){
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN
              |View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE
              |View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }
    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused); if(focused)hideBars();
    }
    @Override protected void onResume(){
        super.onResume();inForeground=true;hideBars();
        if(game!=null&&!paused&&!resultOpen)game.onResume();
        if(lanMatch!=null)lanMatch.resume();
    }
    @Override protected void onPause(){
        inForeground=false;if(game!=null)game.onPause();if(lanMatch!=null)lanMatch.pause();super.onPause();
    }
    @Override protected void onDestroy(){
        if(game!=null){game.dispose();game=null;}leaveLanMatchView();if(lanScreens!=null){lanScreens.close();lanScreens=null;}super.onDestroy();
    }
    @Override public void onBackPressed(){
        if(lanMatch!=null){confirmLeaveLan();return;}
        if(lanScreens!=null&&lanScreens.back())return;
        if("game_controls".equals(screen)||"controls".equals(screen)){showSettings(game!=null);return;}
        if(game!=null){
            if("game_shop".equals(screen)){ closeShop(); return; }
            if("game_settings".equals(screen)){ showPauseOverlay(); return; }
            if(resultOpen){ exitToHome();return; }
            if(paused){resumeGame();return;}
            if(game.hud.dismissFullMap())return;
            requestPause();return;
        }
        if(!"home".equals(screen)){showHome();return;}
        super.onBackPressed();
    }

    private int dp(float v){return Math.round(v*d);}
    private GradientDrawable shape(int color,int edge,int radius){
        GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));if(edge!=0)g.setStroke(dp(1),edge);return g;
    }
    private void panel(View v,int color,int edge){v.setBackground(shape(color,edge,10));}
    private void clickable(View v,int fill,int edge,Runnable fn){
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),shape(fill,edge,8),shape(Color.WHITE,0,8)));
        v.setOnClickListener(q->fn.run());v.setFocusable(true);
    }
    private TextView text(String value,int sp,int color,Typeface type){
        TextView t=new TextView(this);t.setText(value);t.setTextSize(sp);t.setTextColor(color);t.setTypeface(type);
        t.setIncludeFontPadding(false);t.setGravity(Gravity.CENTER_VERTICAL);return t;
    }
    private TextView eyebrow(String value,int color){
        TextView t=text(value,10,color,MONO);t.setLetterSpacing(.1f);return t;
    }
    private LinearLayout col(){LinearLayout a=new LinearLayout(this);a.setOrientation(LinearLayout.VERTICAL);return a;}
    private LinearLayout row(){LinearLayout a=new LinearLayout(this);a.setOrientation(LinearLayout.HORIZONTAL);return a;}
    private void gap(LinearLayout l,int value){
        View v=new View(this);l.addView(v,l.getOrientation()==LinearLayout.HORIZONTAL?new LinearLayout.LayoutParams(dp(value),1):new LinearLayout.LayoutParams(1,dp(value)));
    }
    private void fill(LinearLayout l,View child){
        boolean h=l.getOrientation()==LinearLayout.HORIZONTAL;
        l.addView(child,new LinearLayout.LayoutParams(h?0:-1,h?-1:0,1f));
    }
    private void line(LinearLayout l){View r=new View(this);r.setBackgroundColor(LINE);l.addView(r,new LinearLayout.LayoutParams(-1,dp(1)));}
    private void addLabel(LinearLayout l,String s,int sp,int color,Typeface type){ l.addView(text(s,sp,color,type),new LinearLayout.LayoutParams(-1,-2));}
    private TextView button(String title,boolean hot,Runnable fn){
        TextView b=text(title,14,hot?BG:TEXT,BOLD);b.setGravity(Gravity.CENTER);b.setPadding(dp(13),dp(7),dp(13),dp(7));b.setMinHeight(dp(43));
        b.setAccessibilityDelegate(new View.AccessibilityDelegate(){@Override public void onInitializeAccessibilityNodeInfo(View h,android.view.accessibility.AccessibilityNodeInfo info){super.onInitializeAccessibilityNodeInfo(h,info);info.setClassName("android.widget.Button");}});
        clickable(b,hot?AMBER:PANEL2,hot?0:LINE,fn);return b;
    }
    private ScrollView scroll(View content){ScrollView s=new ScrollView(this);s.setFillViewport(false);s.setClipToPadding(false);s.setVerticalScrollBarEnabled(false);s.addView(content,new ScrollView.LayoutParams(-1,-2));return s;}
    private void pad(LinearLayout v,int pad){v.setPadding(dp(pad),dp(pad),dp(pad),dp(pad));}
    private void frameScreen(String key,String page,Runnable goBack,View content){
        screen=key;
        LinearLayout outer=col();outer.setBackgroundColor(BG);
        outer.addView(toolbar(page,goBack),new LinearLayout.LayoutParams(-1,dp(51)));
        line(outer);fill(outer,content);
        setContentView(outer);hideBars();
    }
    private LinearLayout toolbar(String page,Runnable goBack){
        LinearLayout bar=row();bar.setGravity(Gravity.CENTER_VERTICAL);bar.setPadding(dp(mainPad),0,dp(mainPad),0);
        if(goBack!=null){bar.addView(button("‹  Назад",false,goBack),new LinearLayout.LayoutParams(dp(82),dp(40)));gap(bar,12);}
        bar.addView(new Crest(this),new LinearLayout.LayoutParams(dp(29),dp(29)));gap(bar,10);
        TextView title=text("ФРОНТ: СЕКТОР",17,TEXT,BOLD);title.setLetterSpacing(.065f);bar.addView(title);
        View spacer=new View(this);bar.addView(spacer,new LinearLayout.LayoutParams(0,1,1));
        TextView kicker=eyebrow(page,MINT);kicker.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);bar.addView(kicker);
        return bar;
    }

    private void showHome(){
        screen="home";
        MenuTheme menu=new MenuTheme(this,mainPad);
        setContentView(menu.board(settings,this::showBots,this::startGame,this::showMaps,
            this::showModes,this::openArsenal,()->showSettings(false),this::openLan));
        hideBars();
    }
    private void openLan(){
        if(lanScreens!=null)lanScreens.close();
        screen="lan";lanScreens=new LanScreens(this);lanScreens.open();hideBars();
    }
    void openLanMatch(LanPeer peer){
        if(lanScreens==null||isFinishing()||isDestroyed()||!peer.open()||lanMatch!=null)return;
        screen="lan_match";lanMatch=new LanMatch(this,settings,peer);
        setContentView(lanMatch.view());hideBars();if(inForeground)lanMatch.resume();
    }
    void leaveLanMatchView(){if(lanMatch!=null){LanMatch old=lanMatch;lanMatch=null;old.dispose();}screen="lan";}
    void returnFromLan(){
        leaveLanMatchView();if(lanScreens!=null){LanScreens old=lanScreens;lanScreens=null;old.close();}
        showHome();
    }
    void lanEnded(LanMatch match,LanPeer peer){
        if(lanMatch!=match||lanScreens==null)return;
        leaveLanMatchView();if(peer.pendingResult()!=null)lanScreens.showResults(peer);
        else lanScreens.showLobby();
    }
    void lanChat(LanPeer peer){if(lanScreens!=null)lanScreens.showChat(peer);}
    boolean isCurrentLanMatch(LanMatch match){return match!=null&&lanMatch==match&&lanScreens!=null&&!isFinishing()&&!isDestroyed();}
    void confirmLeaveLan(){LanMatch current=lanMatch;if(current!=null)current.confirmExit();}
    private void choiceStyle(TextView button,boolean on){
        button.setSelected(on);button.setTextColor(on?BG:TEXT);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),
            shape(on?AMBER:PANEL2,on?0:LINE,8),shape(Color.WHITE,0,8)));
    }
    private void showModes(){
        final int[] choice={Settings.clampMode(settings.mode)}, seconds={Settings.clampFlagSeconds(settings.flagSeconds)};
        final TextView[] modes=new TextView[MatchPresentation.NAMES.length];
        LinearLayout outer=col();
        boolean compact=getResources().getConfiguration().screenWidthDp<550;
        outer.setPadding(dp(mainPad),dp(compact?mainPad:10),dp(mainPad),dp(compact?mainPad:9));
        LinearLayout content=compact?col():row();
        LinearLayout options=col();panel(options,PANEL,LINE);pad(options,11);
        addLabel(options,"Как играть?",21,TEXT,BOLD);gap(options,6);
        LinearLayout rules=col();panel(rules,PANEL,LINE);pad(rules,12);
        rules.addView(eyebrow("ПРАВИЛО РАУНДА",MINT));gap(rules,4);
        TextView headline=text("",22,TEXT,BOLD);rules.addView(headline);gap(rules,5);
        TextView rule=text("",14,TEXT,NORMAL);rule.setLineSpacing(dp(2),1f);rules.addView(rule);gap(rules,9);
        LinearLayout clock=col();
        TextView labels=text("Время захвата флага",14,TEXT,BOLD);clock.addView(labels);
        SeekBar scale=new SeekBar(this);
        scale.setContentDescription("Время захвата флага");
        scale.setMax(Settings.FLAG_SECONDS_MAX-Settings.FLAG_SECONDS_MIN);
        scale.setProgress(seconds[0]-Settings.FLAG_SECONDS_MIN);
        scale.setProgressTintList(ColorStateList.valueOf(MINT));scale.setThumbTintList(ColorStateList.valueOf(AMBER));
        scale.setProgressBackgroundTintList(ColorStateList.valueOf(LINE));
        LinearLayout adjust=row();adjust.setGravity(Gravity.CENTER_VERTICAL);
        TextView shorter=button("−",false,()->scale.setProgress(scale.getProgress()-1));
        shorter.setContentDescription("Сократить захват на секунду");
        adjust.addView(shorter,new LinearLayout.LayoutParams(dp(48),dp(48)));
        TextView value=text("",22,AMBER,MONO);value.setGravity(Gravity.CENTER);
        adjust.addView(value,new LinearLayout.LayoutParams(0,dp(48),1));
        TextView longer=button("+",false,()->scale.setProgress(scale.getProgress()+1));
        longer.setContentDescription("Увеличить захват на секунду");
        adjust.addView(longer,new LinearLayout.LayoutParams(dp(48),dp(48)));
        clock.addView(adjust);
        clock.addView(scale,new LinearLayout.LayoutParams(-1,dp(40)));
        addLabel(clock,"8–45 с · по умолчанию 18 с",12,MUTED,NORMAL);
        rules.addView(clock);
        TextView detail=text("",12,MUTED,NORMAL);rules.addView(detail);
        Runnable refresh=()->{
            for(int i=0;i<modes.length;i++)if(modes[i]!=null)choiceStyle(modes[i],choice[0]==i);
            headline.setText(MatchPresentation.name(choice[0]));
            rule.setText(MatchPresentation.objective(choice[0],seconds[0]));
            clock.setVisibility(choice[0]==0?View.VISIBLE:View.GONE);
            detail.setText(choice[0]==2?"После установки: 40 секунд. Отключение требует удержания 5,7 секунды.":
                choice[0]==1?"Раунд заканчивается, когда из игры выходит целая команда.": "");
            detail.setVisibility(choice[0]==0?View.GONE:View.VISIBLE);
            value.setText(seconds[0]+" с");
            shorter.setEnabled(seconds[0]>Settings.FLAG_SECONDS_MIN);shorter.setAlpha(shorter.isEnabled()?1f:.5f);
            longer.setEnabled(seconds[0]<Settings.FLAG_SECONDS_MAX);longer.setAlpha(longer.isEnabled()?1f:.5f);
        };
        for(int i=0;i<modes.length;i++){
            int index=i;
            TextView b=button(MatchPresentation.NAMES[i],false,()->{choice[0]=index;refresh.run();});
            b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);b.setMinimumHeight(dp(48));
            b.setContentDescription(MatchPresentation.NAMES[i]);modes[i]=b;
            options.addView(b,new LinearLayout.LayoutParams(-1,-2));
            if(i+1<modes.length)gap(options,6);
        }
        scale.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            @Override public void onProgressChanged(SeekBar s,int progress,boolean user){
                seconds[0]=Settings.FLAG_SECONDS_MIN+progress;refresh.run();
            }
            @Override public void onStartTrackingTouch(SeekBar s){}
            @Override public void onStopTrackingTouch(SeekBar s){}
        });
        refresh.run();
        content.addView(options,compact?new LinearLayout.LayoutParams(-1,-2):new LinearLayout.LayoutParams(0,-2,.83f));
        gap(content,10);
        content.addView(rules,compact?new LinearLayout.LayoutParams(-1,-2):new LinearLayout.LayoutParams(0,-2,1.17f));
        fill(outer,scroll(content));gap(outer,8);
        outer.addView(button("ПОДТВЕРДИТЬ РЕЖИМ",true,()->{
            settings.mode=choice[0];settings.flagSeconds=seconds[0];settings.save();showHome();
        }),new LinearLayout.LayoutParams(-1,dp(48)));
        frameScreen("modes","РЕЖИМ МАТЧА",this::showHome,outer);
    }
    private void layoutControl(LinearLayout list,boolean inGame){
        list.addView(eyebrow("УПРАВЛЕНИЕ",AMBER));gap(list,5);
        list.addView(button("Раскладка управления",false,()->showControlEditor(inGame)),new LinearLayout.LayoutParams(-1,dp(48)));
        gap(list,4);addLabel(list,"Положение, размер и прозрачность кнопок. Рука переключается кнопкой в матче.",12,MUTED,NORMAL);
    }
    private void showControlEditor(boolean inGame){
        screen=inGame?"game_controls":"controls";
        TouchEditor editor=new TouchEditor(this,settings,()->{
            if(inGame&&game!=null)game.hud.reloadLayout();
            showSettings(inGame);
        },()->showSettings(inGame));
        if(inGame&&overlay!=null){overlay.removeAllViews();overlay.addView(editor,new FrameLayout.LayoutParams(-1,-1));}
        else setContentView(editor);
        hideBars();
    }
    private void showBots(){
        LinearLayout outer=col();
        outer.setPadding(dp(mainPad),dp(10),dp(mainPad),dp(9));
        boolean stack=getResources().getConfiguration().screenWidthDp<570||
            getResources().getConfiguration().fontScale>1.32f;
        LinearLayout panels=stack?col():row();
        LinearLayout controls=col();panel(controls,PANEL,LINE);pad(controls,11);
        controls.addView(eyebrow("НАСТРОЙКИ МАТЧА",AMBER));
        gap(controls,3);addLabel(controls,"Сколько ботов?",22,TEXT,BOLD);
        gap(controls,2);addLabel(controls,"Игрок не входит в это число.",12,MUTED,NORMAL);
        gap(controls,5);
        SeekBar seek=new SeekBar(this);
        seek.setContentDescription("Число ботов");
        seek.setMax(MatchRoster.MAX_BOTS-MatchRoster.MIN_BOTS);
        seek.setProgress(MatchRoster.clampBots(settings.botCount)-MatchRoster.MIN_BOTS);
        seek.setProgressTintList(ColorStateList.valueOf(MINT));seek.setThumbTintList(ColorStateList.valueOf(AMBER));
        seek.setProgressBackgroundTintList(ColorStateList.valueOf(LINE));
        LinearLayout adjust=row();adjust.setGravity(Gravity.CENTER_VERTICAL);
        TextView minus=button("−",false,()->seek.setProgress(seek.getProgress()-1));
        minus.setContentDescription("На одного бота меньше");
        adjust.addView(minus,new LinearLayout.LayoutParams(dp(48),dp(48)));
        gap(adjust,6);
        TextView number=text("",23,AMBER,MONO);number.setGravity(Gravity.CENTER);
        adjust.addView(number,new LinearLayout.LayoutParams(0,dp(48),1));
        gap(adjust,6);
        TextView plus=button("+",false,()->seek.setProgress(seek.getProgress()+1));
        plus.setContentDescription("На одного бота больше");
        adjust.addView(plus,new LinearLayout.LayoutParams(dp(48),dp(48)));
        controls.addView(adjust);
        controls.addView(seek,new LinearLayout.LayoutParams(-1,dp(31)));
        LinearLayout ranges=row();ranges.setGravity(Gravity.CENTER_VERTICAL);
        ranges.addView(text("1 БОТ",10,MUTED,MONO),new LinearLayout.LayoutParams(0,-2,1));
        ranges.addView(text("11 БОТОВ",10,MUTED,MONO));controls.addView(ranges);
        gap(controls,8);line(controls);gap(controls,7);
        controls.addView(eyebrow("СОСТАВ КОМАНД",MINT));gap(controls,4);
        final boolean[] selectedSolo={settings.soloRoster};
        LinearLayout rosterChoice=row();
        TextView[] formats=new TextView[2];
        controls.addView(rosterChoice);

        LinearLayout levelsPanel=col();panel(levelsPanel,PANEL,LINE);pad(levelsPanel,11);
        levelsPanel.addView(eyebrow("СЛОЖНОСТЬ БОТОВ",AMBER));gap(levelsPanel,6);
        final int[] selectedDifficulty={Settings.clampDifficulty(settings.difficulty)};
        TextView[] levels=new TextView[Settings.DIFFICULTIES.length];
        TextView hint=text("",12,MUTED,NORMAL);
        Runnable markDifficulty=()->{
            for(int i=0;i<levels.length;i++)if(levels[i]!=null)choiceStyle(levels[i],selectedDifficulty[0]==i);
            hint.setText(DIFFICULTY_HINTS[selectedDifficulty[0]]);
        };
        // Put both new tiers together. Five one-line buttons in one column of landscape
        // were under-readable, and five full-height rows left the higher tiers out of sight.
        for(int first=0;first<levels.length;first+=3){
            if(first>0)gap(levelsPanel,4);
            LinearLayout levelRow=row();
            levelsPanel.addView(levelRow,new LinearLayout.LayoutParams(-1,-2));
            for(int i=first;i<Math.min(levels.length,first+3);i++){
                final int choice=i;
                TextView b=button(Settings.DIFFICULTIES[i],false,()->{selectedDifficulty[0]=choice;markDifficulty.run();});
                b.setTextSize(13);b.setPadding(dp(4),dp(6),dp(4),dp(6));b.setMinHeight(dp(48));
                levels[i]=b;levelRow.addView(b,new LinearLayout.LayoutParams(0,-2,1));
                if(i+1<Math.min(levels.length,first+3))gap(levelRow,4);
            }
        }
        gap(levelsPanel,5);levelsPanel.addView(hint,new LinearLayout.LayoutParams(-1,-2));
        markDifficulty.run();
        gap(levelsPanel,9);line(levelsPanel);gap(levelsPanel,7);
        LinearLayout scoreLine=row();scoreLine.setGravity(Gravity.CENTER_VERTICAL);
        TextView format=text("",22,TEXT,MONO);scoreLine.addView(format,new LinearLayout.LayoutParams(-2,-2));
        gap(scoreLine,10);TextView details=text("",12,MUTED,NORMAL);scoreLine.addView(details,new LinearLayout.LayoutParams(0,-2,1));
        levelsPanel.addView(scoreLine);gap(levelsPanel,5);
        TextView friendly=text("",14,TeamBrand.RED,BOLD);levelsPanel.addView(friendly);
        gap(levelsPanel,3);
        TextView rivals=text("",14,TeamBrand.BLUE,BOLD);levelsPanel.addView(rivals);

        Runnable refresh=()->{
            MatchRoster roster=new MatchRoster(MatchRoster.MIN_BOTS+seek.getProgress(),selectedSolo[0]);
            for(int i=0;i<formats.length;i++)if(formats[i]!=null)choiceStyle(formats[i],(i==1)==selectedSolo[0]);
            number.setText(MatchRoster.botLabel(roster.botCount));
            format.setText(roster.sizeLabel());
            friendly.setText(TeamBrand.name(0)+": "+(roster.allies()==0?"только ты":"ты и "+MatchRoster.botLabel(roster.allies())));
            rivals.setText(TeamBrand.name(1)+": "+MatchRoster.botLabel(roster.amber));
            details.setText(roster.explanation());
            minus.setEnabled(roster.botCount>MatchRoster.MIN_BOTS);minus.setAlpha(minus.isEnabled()?1f:.47f);
            plus.setEnabled(roster.botCount<MatchRoster.MAX_BOTS);plus.setAlpha(plus.isEnabled()?1f:.47f);
        };
        for(int i=0;i<formats.length;i++){
            final boolean solo=i==1;
            TextView select=button(new MatchRoster(7,solo).formatLabel(),false,()->{selectedSolo[0]=solo;refresh.run();});
            select.setTextSize(12);select.setPadding(dp(5),dp(6),dp(5),dp(6));
            select.setMinimumHeight(dp(48));formats[i]=select;
            rosterChoice.addView(select,new LinearLayout.LayoutParams(0,-2,1));
            if(i==0)gap(rosterChoice,5);
        }
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            @Override public void onProgressChanged(SeekBar s,int progress,boolean user){refresh.run();}
            @Override public void onStartTrackingTouch(SeekBar s){}
            @Override public void onStopTrackingTouch(SeekBar s){}
        });
        refresh.run();
        if(stack){
            panels.addView(controls,new LinearLayout.LayoutParams(-1,-2));gap(panels,9);
            panels.addView(levelsPanel,new LinearLayout.LayoutParams(-1,-2));
        }else{
            panels.addView(controls,new LinearLayout.LayoutParams(0,-2,.94f));gap(panels,9);
            panels.addView(levelsPanel,new LinearLayout.LayoutParams(0,-2,1.06f));
        }
        ScrollView view=scroll(panels);view.setVerticalScrollBarEnabled(true);
        fill(outer,view);
        gap(outer,6);
        TextView confirm=button("ПОДТВЕРДИТЬ",true,()->{
            settings.botCount=MatchRoster.MIN_BOTS+seek.getProgress();settings.soloRoster=selectedSolo[0];
            settings.difficulty=selectedDifficulty[0];settings.save();showHome();
        });
        confirm.setMinHeight(dp(48));outer.addView(confirm,new LinearLayout.LayoutParams(-1,-2));
        frameScreen("bots","СОСТАВ МАТЧА",this::showHome,outer);
    }

    private void showMaps(){
        LinearLayout outer=col();
        outer.setPadding(dp(mainPad),dp(10),dp(mainPad),dp(9));
        boolean stack=getResources().getConfiguration().screenWidthDp<490||
            getResources().getConfiguration().screenHeightDp<245||
            getResources().getConfiguration().fontScale>1.42f;
        LinearLayout scene=stack?col():row();
        // Preview is local to this screen, just like bot count and match mode.
        final int[] previewed={ArenaSelection.clamp(settings.mapIndex)};
        TextView confirm=button("ПОДТВЕРДИТЬ",true,()->{
            settings.mapIndex=previewed[0];
            settings.save();
            showHome();
        });
        confirm.setMinHeight(dp(48));
        int n=MapData.ALL.length;
        LinearLayout[] rows=new LinearLayout[n];
        TextView[] names=new TextView[n], tags=new TextView[n];
        LinearLayout preview=col();panel(preview,PANEL,LINE);
        LinearLayout header=col();header.setPadding(dp(11),dp(8),dp(11),dp(5));
        header.addView(eyebrow("ПЛАН ВЫБРАННОЙ АРЕНЫ",MUTED));
        TextView title=text("",25,TEXT,BOLD);header.addView(title);
        preview.addView(header);line(preview);
        MapPreview board=new MapPreview(this,ArenaSelection.at(previewed[0]),false);
        if(stack)preview.addView(board,new LinearLayout.LayoutParams(-1,dp(143)));else fill(preview,board);
        line(preview);
        LinearLayout metadata=col();metadata.setPadding(dp(11),dp(7),dp(11),dp(7));
        TextView count=eyebrow("",AMBER);metadata.addView(count);
        gap(metadata,3);
        TextView subtitle=text("",12,TEXT,NORMAL);metadata.addView(subtitle);
        preview.addView(metadata);
        if(stack)scene.addView(preview,new LinearLayout.LayoutParams(-1,-2));
        else{
            // The action belongs to the selected plan, not to the catalog rail.
            // Five real 48 dp targets stay visible beside it on a wide landscape display.
            LinearLayout launch=col();fill(launch,preview);gap(launch,7);
            launch.addView(confirm,new LinearLayout.LayoutParams(-1,-2));
            scene.addView(launch,new LinearLayout.LayoutParams(0,-1,1.24f));
        }
        gap(scene,9);

        LinearLayout rail=col();panel(rail,PANEL,LINE);
        TextView railTitle=eyebrow("ВЫБОР АРЕНЫ  ·  "+n,MINT);
        railTitle.setPadding(dp(10),dp(7),dp(10),dp(7));rail.addView(railTitle,new LinearLayout.LayoutParams(-1,-2));line(rail);
        LinearLayout list=col();
        ScrollView listViewport=stack?null:scroll(list);
        if(listViewport!=null)listViewport.setVerticalScrollBarEnabled(true);
        final Runnable[] update=new Runnable[1];
        final Runnable refresh=()->{
            int focused=previewed[0];
            MapData map=ArenaSelection.at(focused);
            title.setText(map.name);board.select(map);
            count.setText("ХОДОВЫЕ КЛЕТКИ · "+ArenaSelection.walkable(map)+"  /  "+MatchPresentation.mapTag(settings.mode));
            subtitle.setText(map.subtitle);
            for(int i=0;i<rows.length;i++)if(rows[i]!=null){
                MapData entry=ArenaSelection.at(i);
                boolean chosen=i==focused;
                rows[i].setSelected(chosen);
                rows[i].setContentDescription(entry.name+", сетка "+entry.width+" на "+entry.height+
                    (chosen?", выбрана":""));
                names[i].setTextColor(chosen?MINT:TEXT);tags[i].setTextColor(chosen?MINT:MUTED);
                final int index=i;
                clickable(rows[i],chosen?PANEL2:PANEL,0,()->{
                    if(previewed[0]==index)return;
                    previewed[0]=index;
                    update[0].run();
                });
            }
        };
        for(int i=0;i<n;i++){
            MapData map=MapData.ALL[i];
            LinearLayout item=row();item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(dp(9),dp(5),dp(9),dp(5));item.setMinimumHeight(dp(48));rows[i]=item;
            TextView number=eyebrow(String.format(Locale.ROOT,"%02d",i+1),AMBER);
            item.addView(number,new LinearLayout.LayoutParams(dp(26),-2));
            LinearLayout copy=col();
            TextView name=text(map.name,17,TEXT,BOLD);names[i]=name;
            copy.addView(name,new LinearLayout.LayoutParams(-1,-2));
            TextView metric=eyebrow(map.width+"×"+map.height+(i>=3?"  ·  НОВАЯ":""),MUTED);tags[i]=metric;
            copy.addView(metric,new LinearLayout.LayoutParams(-1,-2));
            item.addView(copy,new LinearLayout.LayoutParams(0,-2,1));
            list.addView(item,new LinearLayout.LayoutParams(-1,-2));
            if(i+1<n)line(list);
        }
        update[0]=refresh;
        refresh.run();
        if(stack){
            rail.addView(list,new LinearLayout.LayoutParams(-1,-2));
            scene.addView(rail,new LinearLayout.LayoutParams(-1,-2));
            ScrollView stacked=scroll(scene);stacked.setVerticalScrollBarEnabled(true);fill(outer,stacked);
        }else{
            fill(rail,listViewport);
            scene.addView(rail,new LinearLayout.LayoutParams(0,-1,1));
            fill(outer,scene);
            listViewport.post(()->{
                LinearLayout chosen=rows[previewed[0]];
                int height=listViewport.getHeight();
                if(height>0&&chosen.getBottom()>height)listViewport.scrollTo(0,chosen.getBottom()-height);
            });
        }
        if(stack){gap(outer,7);outer.addView(confirm,new LinearLayout.LayoutParams(-1,-2));}
        frameScreen("maps","ПОЛЕВЫЕ КАРТЫ",this::showHome,outer);
    }
    private void openArsenal(){
        arsenalPreview=settings.weaponIndex;
        arsenalGroup=Arsenal.ALL[arsenalPreview].group;
        arsenalScrollY=0;
        showArsenal();
    }
    private int firstWeaponIn(int group){
        for(int i=0;i<Arsenal.ALL.length;i++)if(Arsenal.ALL[i].group==group)return i;
        return settings.weaponIndex;
    }
    private int weaponsIn(int group){
        int count=0;for(Arsenal.Weapon w:Arsenal.ALL)if(w.group==group)count++;
        return count;
    }
    // Shared category rail. Its buttons retain their 48dp touch target even when the viewport is narrow.
    private HorizontalScrollView groupRail(int group,IntConsumer change){
        HorizontalScrollView scroll=new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(true);scroll.setClipToPadding(false);scroll.setScrollbarFadingEnabled(true);
        LinearLayout items=row();View selected=null;
        for(int i=0;i<Arsenal.GROUP_LABELS.length;i++){
            final int choice=i;boolean active=i==group;
            TextView tab=button(Arsenal.GROUP_LABELS[i],active,()->{if(choice!=group)change.accept(choice);});
            tab.setTextSize(13);tab.setSingleLine(true);tab.setMinWidth(dp(48));tab.setSelected(active);
            tab.setPadding(dp(9),dp(6),dp(9),dp(6));
            tab.setContentDescription("Категория: "+Arsenal.GROUP_LABELS[i]+", образцов: "+weaponsIn(i));
            items.addView(tab,new LinearLayout.LayoutParams(-2,dp(48)));
            if(active)selected=tab;
            if(i+1<Arsenal.GROUP_LABELS.length)gap(items,5);
        }
        scroll.addView(items,new HorizontalScrollView.LayoutParams(-2,-2));
        final View show=selected;
        scroll.post(()->{if(show!=null&&show.getRight()>scroll.getWidth())scroll.scrollTo(Math.max(0,show.getRight()-scroll.getWidth()),0);});
        return scroll;
    }

    private void showArsenal(){
        LinearLayout page=col();pad(page,mainPad);
        page.addView(groupRail(arsenalGroup,group->{
            arsenalGroup=group;arsenalPreview=firstWeaponIn(group);arsenalScrollY=0;showArsenal();
        }));
        gap(page,7);
        LinearLayout outer=row();fill(page,outer);
        LinearLayout list=col();
        ScrollView roster=scroll(list);roster.setVerticalScrollBarEnabled(true);
        View[] selectedRow={null};
        for(int i=0;i<Arsenal.ALL.length;i++){
            final int idx=i;Arsenal.Weapon w=Arsenal.ALL[i];
            if(w.group!=arsenalGroup)continue;
            boolean chosen=settings.weaponIndex==i, preview=arsenalPreview==i;
            LinearLayout item=col();item.setGravity(Gravity.CENTER_VERTICAL);item.setPadding(dp(9),dp(6),dp(8),dp(6));
            item.setMinimumHeight(dp(48));item.setSelected(chosen);
            clickable(item,preview?PANEL2:BG,chosen?AMBER:0,()->{
                arsenalScrollY=roster.getScrollY();arsenalPreview=idx;
                settings.weaponIndex=idx;settings.save();showArsenal();
            });
            item.setContentDescription(w.name+(chosen?", выбран":", выбрать стартовым"));
            addLabel(item,w.name,16,chosen?AMBER:TEXT,BOLD);gap(item,2);
            addLabel(item,chosen?"Стартовый комплект":w.kind,11,chosen?MINT:MUTED,NORMAL);
            list.addView(item,new LinearLayout.LayoutParams(-1,-2));if(preview)selectedRow[0]=item;
            line(list);
        }
        LinearLayout catalog=col();
        addLabel(catalog,weaponsIn(arsenalGroup)+" / "+Arsenal.ALL.length+" · СТАРТОВЫЙ КОМПЛЕКТ",10,MINT,MONO);
        gap(catalog,5);fill(catalog,roster);
        android.content.res.Configuration config=getResources().getConfiguration();
        int width=config.screenWidthDp;
        boolean wide=width>=600 && width>=config.screenHeightDp*2.04f && config.fontScale<=1.28f;
        outer.addView(catalog,new LinearLayout.LayoutParams(dp(width>=720?206:Math.max(126,Math.min(170,width/4))),-1));gap(outer,12);
        int weapon=arsenalPreview,skin=settings.getSkin(weapon);Arsenal.Weapon selected=Arsenal.ALL[weapon];
        LinearLayout right=col();panel(right,PANEL,LINE);
        TextView name=text(selected.name,22,TEXT,BOLD);
        String price=selected.price==0?"БАЗОВЫЙ":selected.price+" кр.";
        TextView charge=text(price,13,MINT,MONO);charge.setContentDescription("Цена в снабжении: "+price);
        TextView capacity=text("МАГАЗИН • "+selected.mag,11,MINT,MONO);
        TextView mode=text(selected.modeLabel,11,MUTED,MONO);
        if(wide){
            // Preserve a tall artwork stage: on wide phones the header needs only one band.
            LinearLayout top=row();top.setGravity(Gravity.CENTER_VERTICAL);
            top.setPadding(dp(10),dp(7),dp(10),dp(5));
            name.setMaxLines(2);mode.setMaxLines(2);
            top.addView(name,new LinearLayout.LayoutParams(0,-2,1.13f));gap(top,8);
            top.addView(capacity,new LinearLayout.LayoutParams(0,-2,.76f));gap(top,8);
            top.addView(mode,new LinearLayout.LayoutParams(0,-2,1.11f));gap(top,8);
            top.addView(charge);
            right.addView(top,new LinearLayout.LayoutParams(-1,-2));
        }else{
            LinearLayout top=col();top.setPadding(dp(10),dp(7),dp(10),dp(4));
            LinearLayout heading=row();heading.setGravity(Gravity.CENTER_VERTICAL);
            heading.addView(name,new LinearLayout.LayoutParams(0,-2,1));heading.addView(charge);
            top.addView(heading);gap(top,4);
            LinearLayout specs=row();specs.setGravity(Gravity.CENTER_VERTICAL);
            specs.addView(capacity,new LinearLayout.LayoutParams(0,-2,1.05f));
            gap(specs,5);specs.addView(mode,new LinearLayout.LayoutParams(0,-2,1.4f));
            top.addView(specs);right.addView(top,new LinearLayout.LayoutParams(-1,-2));
        }
        fill(right,new WeaponPreview(this,weapon,skin,settings.detail,selected.supportsQuietModule&&settings.quietModule(selected.id)));
        String description=selected.description+(selected.supportsQuietModule?"  ·  Съёмный модуль в матче.":"");
        TextView desc=text(description,11,MUTED,NORMAL);desc.setMaxLines(wide?3:2);
        desc.setPadding(dp(10),dp(2),dp(10),dp(3));
        if(wide)desc.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout skins=row();skins.setPadding(dp(7),wide?dp(3):0,dp(7),dp(6));
        for(int i=0;i<selected.skins.length;i++){
            final int idx=i; Arsenal.Skin alt=selected.skins[i];
            TextView b=button((skin==i?"●  ":"")+alt.name,skin==i,()->{
                arsenalScrollY=roster.getScrollY();settings.setSkin(weapon,idx);settings.save();showArsenal();
            });
            b.setTextSize(13);
            if(wide){b.setMaxLines(2);b.setEllipsize(android.text.TextUtils.TruncateAt.END);b.setPadding(dp(5),dp(3),dp(5),dp(3));}
            skins.addView(b,new LinearLayout.LayoutParams(0,dp(46),1));if(i+1<selected.skins.length)gap(skins,7);
        }
        if(wide){
            LinearLayout footer=row();footer.setGravity(Gravity.CENTER_VERTICAL);
            footer.addView(desc,new LinearLayout.LayoutParams(0,-2,1f));
            footer.addView(skins,new LinearLayout.LayoutParams(0,-2,1.26f));
            right.addView(footer,new LinearLayout.LayoutParams(-1,-2));
        }else{
            right.addView(desc);right.addView(skins);
        }
        fill(outer,right);
        frameScreen("arsenal","АРСЕНАЛ • "+Arsenal.ALL.length,this::showHome,page);
        roster.post(()->{
            View item=selectedRow[0];int y=arsenalScrollY;
            if(item!=null){
                if(item.getTop()<y)y=item.getTop();
                if(item.getBottom()>y+roster.getHeight())y=item.getBottom()-roster.getHeight();
            }
            roster.scrollTo(0,Math.max(0,y));
        });
    }

    private void showSettings(boolean inGame){
        Runnable back=inGame?this::showPauseOverlay:this::showHome;
        LinearLayout wrapper=col();wrapper.setBackgroundColor(BG);
        LinearLayout area=row();pad(area,mainPad);
        LinearLayout presets=col();presets.addView(eyebrow("5 УРОВНЕЙ ГРАФИКИ",MINT));gap(presets,7);
        qualityIndicator=text(settings.qualityLabel(),21,TEXT,BOLD);presets.addView(qualityIndicator);gap(presets,8);
        LinearLayout items=col();
        presetButtons=new TextView[Settings.PRESETS.length];
        for(int i=0;i<Settings.PRESETS.length;i++){
            final int p=i;boolean selected=settings.preset==i;
            TextView b=button((selected?"●  ":"")+Settings.PRESETS[i],selected,()->{settings.applyPreset(p);settings.save();showSettings(inGame);});
            b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);b.setTextSize(13);presetButtons[i]=b;
            items.addView(b,new LinearLayout.LayoutParams(-1,dp(40)));if(i<4)gap(items,4);
        }
        fill(presets,scroll(items));
        gap(presets,5);
        manualIndicator=text(settings.preset==Settings.CUSTOM?"Ручной режим":"Можно изменить каждый параметр справа",11,MUTED,NORMAL);
        presets.addView(manualIndicator);
        profileNumbers=text("",11,MUTED,MONO);
        presets.addView(profileNumbers);refreshProfileNumbers();
        area.addView(presets,new LinearLayout.LayoutParams(dp(getResources().getConfiguration().screenWidthDp>=720?192:153),-1));gap(area,12);
        LinearLayout list=col();panel(list,PANEL,LINE);pad(list,12);
        addLabel(list,"Ручная настройка",21,TEXT,BOLD);gap(list,4);
        addLabel(list,"Изменения сохраняются сразу",11,MUTED,NORMAL);gap(list,8);
        if(inGame&&game!=null){
            WorldRenderer.Stats m=game.renderStats();
            if(m.pixelWidth>0&&m.triangles>0){
                addLabel(list,"Последний кадр: "+m.pixelWidth+" × "+m.pixelHeight+" px · "+m.triangles+" треуг.",
                    11,MUTED,MONO);gap(list,6);
            }
        }
        layoutControl(list,inGame);
        gap(list,10);line(list);
        gap(list,8);list.addView(eyebrow("ИЗОБРАЖЕНИЕ",AMBER));
        slider(list,"Яркость",65,145,Math.round(settings.brightness*100),"%", v->settings.brightness=v/100f,true);
        slider(list,"Масштаб рендера",50,100,Math.round(settings.renderScale*100),"%", v->settings.renderScale=v/100f,true);
        slider(list,"Угол обзора",60,95,settings.fov,"°",v->settings.fov=v,true);
        slider(list,"Дальность отрисовки",10,32,settings.distance,"",v->settings.distance=v,true);
        fpsControl(list);
        gap(list,9);list.addView(eyebrow("ДЕТАЛИ И ЭФФЕКТЫ",AMBER));
        slider(list,"Детализация мира",0,4,settings.sceneDetail," / 4",v->settings.sceneDetail=v,true);
        toggle(list,"Детализация оружия",settings.detail,b->settings.detail=b,true);
        toggle(list,"Детали окружения",settings.decor,b->settings.decor=b,true);
        toggle(list,"Частицы и вспышки",settings.particles,b->settings.particles=b,true);
        toggle(list,"Контактные тени",settings.shadows,b->settings.shadows=b,true);
        gap(list,12);list.addView(eyebrow("УПРАВЛЕНИЕ И ИНТЕРФЕЙС",AMBER));gap(list,5);
        slider(list,"Чувствительность",50,200,Math.round(settings.sensitivity*100),"%",v->settings.sensitivity=v/100f,false);
        toggle(list,"Мини-карта",settings.minimap,b->settings.minimap=b,false);
        addLabel(list,"Удерживайте карту: схема откроется по центру. Другими пальцами можно двигаться и осматриваться.",11,MUTED,NORMAL);
        toggle(list,"Звук",settings.sound,b->settings.sound=b,false);
        fill(area,scroll(list));
        if(!inGame){frameScreen("settings","ПАРАМЕТРЫ ИГРЫ",back,area);return;}

        screen="game_settings";
        wrapper.addView(toolbar("ПАРАМЕТРЫ ИГРЫ",back),new LinearLayout.LayoutParams(-1,dp(51)));
        line(wrapper);fill(wrapper,area);
        if(overlay!=null){overlay.removeAllViews();overlay.addView(wrapper,new FrameLayout.LayoutParams(-1,-1));}
    }
    private void refreshProfileNumbers(){
        if(profileNumbers==null)return;
        profileNumbers.setText(Math.round(settings.renderScale*100)+"% кадра · "+settings.cap+" FPS макс.\n"+
                "Дальность "+settings.distance+" · детали "+(settings.sceneDetail+1)+"/5");
    }
    private interface SetInt {void set(int i);}
    private interface SetBool {void set(boolean b);}
    private void changed(boolean graphics){
        if(graphics&&settings.preset!=Settings.CUSTOM){
            settings.setCustom();if(qualityIndicator!=null)qualityIndicator.setText("Вручную");if(manualIndicator!=null)manualIndicator.setText("Ручной режим");
            if(presetButtons!=null)for(int i=0;i<presetButtons.length;i++){
                final int choice=i;TextView b=presetButtons[i];b.setText(Settings.PRESETS[i]);b.setTextColor(TEXT);
                clickable(b,PANEL2,LINE,()->{boolean inGame="game_settings".equals(screen);settings.applyPreset(choice);settings.save();showSettings(inGame);});
            }
        }
        refreshProfileNumbers();settings.save();
    }
    private void slider(LinearLayout list,String label,int low,int high,int start,String suffix,SetInt setter,boolean graphics){
        LinearLayout top=row();top.setGravity(Gravity.CENTER_VERTICAL);top.setPadding(0,dp(7),0,0);
        TextView name=text(label,14,TEXT,NORMAL);top.addView(name,new LinearLayout.LayoutParams(0,-2,1f));
        TextView value=text(start+suffix,12,AMBER,MONO);top.addView(value);list.addView(top);
        SeekBar seek=new SeekBar(this);
        seek.setContentDescription(label);seek.setMax(high-low);seek.setProgress(start-low);
        seek.setProgressTintList(ColorStateList.valueOf(MINT));seek.setThumbTintList(ColorStateList.valueOf(AMBER));
        seek.setProgressBackgroundTintList(ColorStateList.valueOf(LINE));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            @Override public void onProgressChanged(SeekBar s,int progress,boolean user){if(user){int v=low+progress;value.setText(v+suffix);setter.set(v);changed(graphics);}}
            @Override public void onStartTrackingTouch(SeekBar s){}
            @Override public void onStopTrackingTouch(SeekBar s){}
        });
        list.addView(seek,new LinearLayout.LayoutParams(-1,dp(35)));line(list);
    }
    private void toggle(LinearLayout list,String label,boolean checked,SetBool setter,boolean graphics){
        Switch sw=new Switch(this);sw.setText(label);sw.setTextColor(TEXT);sw.setTextSize(14);sw.setTypeface(NORMAL);
        sw.setThumbTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked},new int[]{}},new int[]{MINT,MUTED}));
        sw.setTrackTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked},new int[]{}},new int[]{0xff397564,LINE}));
        sw.setShowText(false);sw.setChecked(checked);sw.setOnCheckedChangeListener((b,on)->{setter.set(on);changed(graphics);});
        list.addView(sw,new LinearLayout.LayoutParams(-1,dp(43)));line(list);
    }
    private void fpsControl(LinearLayout list){
        LinearLayout r=row();r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(0,dp(4),0,dp(4));
        TextView name=text("Лимит FPS",14,TEXT,NORMAL);r.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        int[] limits={30,45,60};TextView[] bs=new TextView[limits.length];
        for(int i=0;i<limits.length;i++){
            final int fps=limits[i];
            TextView b=button(""+fps,fps==settings.cap,()->{
                settings.cap=fps;
                for(int j=0;j<bs.length;j++){
                    boolean on=limits[j]==fps;bs[j].setTextColor(on?BG:TEXT);bs[j].setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),shape(on?AMBER:PANEL2,on?0:LINE,8),shape(Color.WHITE,0,8)));
                }
                changed(true);
            });
            bs[i]=b;b.setPadding(dp(5),0,dp(5),0);b.setTextSize(12);b.setContentDescription(fps+" кадров в секунду");
            r.addView(b,new LinearLayout.LayoutParams(dp(45),dp(39)));if(i+1<limits.length)gap(r,5);
        }
        list.addView(r);line(list);
    }

    private void startGame(){
        if(game!=null){game.dispose();game=null;}
        resultOpen=false;paused=false;screen="game";
        gameFrame=new FrameLayout(this);gameFrame.setBackgroundColor(BG);
        game=new Game(this,settings,settings.mapIndex,settings.weaponIndex,settings.getSkin(settings.weaponIndex));
        gameFrame.addView(game.view(),new FrameLayout.LayoutParams(-1,-1));
        overlay=new FrameLayout(this);overlay.setVisibility(View.GONE);
        gameFrame.addView(overlay,new FrameLayout.LayoutParams(-1,-1));
        setContentView(gameFrame);hideBars();
        if(inForeground)game.onResume();
    }
    public void requestPause(){
        runOnUiThread(()->{
            if(game==null||paused||resultOpen)return;
            paused=true;game.onPause();showPauseOverlay();
        });
    }
    private void resumeGame(){
        if(game==null)return;
        overlay.removeAllViews();overlay.setVisibility(View.GONE);
        paused=false;screen="game";hideBars();if(inForeground)game.onResume();
    }
    private void exitToHome(){
        Game old=game;game=null;
        if(old!=null)old.dispose();gameFrame=null;overlay=null;paused=false;resultOpen=false;showHome();
    }
    private LinearLayout modal(){
        overlay.removeAllViews();overlay.setVisibility(View.VISIBLE);overlay.setClickable(true);overlay.setBackgroundColor(0xe509131a);
        LinearLayout box=col();panel(box,PANEL,LINE);pad(box,14);
        int max=getResources().getConfiguration().screenWidthDp-24;
        FrameLayout.LayoutParams m=new FrameLayout.LayoutParams(dp(Math.min(384,max)),-2,Gravity.CENTER);
        overlay.addView(box,m);return box;
    }
    private void showPauseOverlay(){
        if(game==null||resultOpen)return;
        screen="paused";paused=true;
        LinearLayout box=modal();
        box.addView(eyebrow("МАТЧ ПРИОСТАНОВЛЕН",AMBER));gap(box,5);addLabel(box,"Пауза",26,TEXT,BOLD);
        gap(box,8);addLabel(box,MatchPresentation.objective(game.sim.mode,game.sim.flagSeconds),12,MUTED,NORMAL);gap(box,10);
        box.addView(button("ПРОДОЛЖИТЬ",true,this::resumeGame));
        if(game.inBuyPhase()){
            gap(box,6);box.addView(button("Снабжение",false,()->openShop(true)));
        }
        gap(box,6);LinearLayout actions=row();
        actions.addView(button("Настройки",false,()->showSettings(true)),new LinearLayout.LayoutParams(0,dp(43),1));
        gap(actions,6);actions.addView(button("В меню",false,this::exitToHome),new LinearLayout.LayoutParams(0,dp(43),1));
        box.addView(actions);
    }

    public void requestShop(){
        runOnUiThread(()->{
            if(game==null||paused||resultOpen||!game.inBuyPhase())return;
            openShop(false);
        });
    }

    private void closeShop(){
        if(game==null||resultOpen)return;
        if(shopFromPause)showPauseOverlay();else resumeGame();
    }

    private void openShop(boolean fromPause){
        if(game==null||resultOpen||!game.inBuyPhase()||"game_shop".equals(screen))return;
        if(!paused){paused=true;game.onPause();}
        shopFromPause=fromPause;shopArmorTab=true;screen="game_shop";
        showShop(Arsenal.ALL[game.currentWeapon()].group);
    }
    private void showShop(int group){
        if(game==null||!"game_shop".equals(screen))return;
        LinearLayout shell=col();shell.setBackgroundColor(BG);
        shell.addView(toolbar("СНАБЖЕНИЕ",this::closeShop),new LinearLayout.LayoutParams(-1,dp(47)));line(shell);
        LinearLayout center=col();
        center.setPadding(dp(mainPad),dp(7),dp(mainPad),dp(7));
        LinearLayout head=row();head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(text("Снабжение",22,TEXT,BOLD),new LinearLayout.LayoutParams(0,-2,1));
        TextView credits=text("",18,AMBER,MONO);head.addView(credits);center.addView(head);
        TextView budget=text("ПОДГОТОВКА НА ПАУЗЕ    •    За раунд: +3 500 победа / +2 500 иначе",11,MUTED,NORMAL);
        center.addView(budget);gap(center,4);
        android.content.res.Configuration shopConfig=getResources().getConfiguration();
        boolean inlineKit=shopConfig.screenWidthDp>=760&&shopConfig.fontScale<=1.28f;
        LinearLayout shopRail=row();
        if(inlineKit){
            shopRail.addView(groupRail(group,this::showShop),new LinearLayout.LayoutParams(0,dp(48),1));
            gap(shopRail,8);center.addView(shopRail);
        }else center.addView(groupRail(group,this::showShop));
        gap(center,5);
        LinearLayout panes=row();
        final TextView[] weaponButtons=new TextView[Arsenal.ALL.length],orbButtons=new TextView[ORB_NAMES.length];
        final TextView[] counts=new TextView[ORB_NAMES.length],armorButtons=new TextView[3];
        TextView defenseStatus=text("",11,MUTED,NORMAL);
        TextView feedback=text("Цены списываются из общего бюджета. Защита действует один раунд.",12,MUTED,NORMAL);
        feedback.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        Runnable refresh=()->{
            if(game==null)return;
            credits.setText(game.credits()+" кр.");
            credits.setContentDescription("Кредиты: "+game.credits());
            for(int i=0;i<weaponButtons.length;i++){
                TextView b=weaponButtons[i];if(b==null)continue;
                boolean equipped=i==game.currentWeapon();int price=game.priceWeapon(i);
                b.setText(equipped?"Выбрано":price==0?"Взять":price+" кр.");
                b.setContentDescription((equipped?"Выбрано: ":"Взять ")+Arsenal.ALL[i].name+(equipped||price==0?"":", "+price+" кредитов"));
                b.setEnabled(!equipped);
                b.setAlpha(equipped?.67f:1f);
                b.setTextColor(!equipped&&price>game.credits()?MUTED:TEXT);
            }
            int tier=game.armorTier();
            String defense=tier==RoundArmor.NONE?"Сейчас: без брони":"Сейчас: "+RoundArmor.name(tier);
            defenseStatus.setText(inlineKit?defense:defense+"  ·  Список прокручивается");
            for(int i=RoundArmor.VEST;i<=RoundArmor.VEST_HELMET;i++){
                TextView b=armorButtons[i];if(b==null)continue;
                int price=game.armorPrice(i);boolean equipped=price==0;
                b.setText(equipped?"Куплено":price+" кр.");
                b.setContentDescription(equipped?RoundArmor.name(i)+": куплено":
                    "Купить "+RoundArmor.name(i)+", "+price+" кредитов");
                b.setEnabled(!equipped);b.setAlpha(equipped?.67f:1f);
                b.setTextColor(!equipped&&price>game.credits()?MUTED:TEXT);
            }
            for(int i=0;i<orbButtons.length;i++){
                TextView b=orbButtons[i];if(b==null)continue;
                int count=game.orbCount(i),price=game.priceOrb(i);
                counts[i].setText("Запас: "+count+" / 2");
                b.setText(count>=2?"Полный запас":price+" кр.");
                b.setContentDescription(count>=2?ORB_NAMES[i]+": полный запас":"Купить "+ORB_NAMES[i]+", "+price+" кредитов");
                b.setEnabled(count<2);b.setAlpha(count>=2?.67f:1f);
            }
        };
        LinearLayout weapons=col();
        for(int i=0;i<Arsenal.ALL.length;i++){
            final int choice=i;Arsenal.Weapon w=Arsenal.ALL[i];
            if(w.group!=group)continue;
            LinearLayout item=row();item.setGravity(Gravity.CENTER_VERTICAL);item.setMinimumHeight(dp(48));
            LinearLayout names=col();names.addView(text(w.name,16,TEXT,BOLD));
            names.addView(text(w.modeLabel+" • "+w.mag,11,MUTED,NORMAL));
            item.addView(names,new LinearLayout.LayoutParams(0,-2,1));gap(item,5);
            TextView select=button("",false,()->{
                if(game==null)return;
                feedback.setText(game.buyWeapon(choice));refresh.run();
            });
            select.setPadding(dp(5),dp(4),dp(5),dp(4));select.setTextSize(13);
            weaponButtons[i]=select;item.addView(select,new LinearLayout.LayoutParams(dp(89),dp(46)));
            weapons.addView(item);line(weapons);
        }
        ScrollView weaponScroll=scroll(weapons);weaponScroll.setVerticalScrollBarEnabled(true);
        panes.addView(weaponScroll,new LinearLayout.LayoutParams(0,-1,1.38f));gap(panes,12);
        LinearLayout side=col();
        LinearLayout tabs=row();
        TextView protection=button("Защита",shopArmorTab,()->{if(!shopArmorTab){shopArmorTab=true;showShop(group);}});
        protection.setSelected(shopArmorTab);protection.setPadding(dp(4),dp(5),dp(4),dp(5));
        tabs.addView(protection,new LinearLayout.LayoutParams(0,dp(48),1));gap(tabs,5);
        TextView gadgets=button("Гаджеты",!shopArmorTab,()->{if(shopArmorTab){shopArmorTab=false;showShop(group);}});
        gadgets.setSelected(!shopArmorTab);gadgets.setPadding(dp(4),dp(5),dp(4),dp(5));
        tabs.addView(gadgets,new LinearLayout.LayoutParams(0,dp(48),1));
        if(inlineKit)shopRail.addView(tabs,new LinearLayout.LayoutParams(dp(192),dp(48)));
        else {side.addView(tabs);gap(side,4);}
        LinearLayout armor=col();armor.addView(defenseStatus);gap(armor,3);
        for(int i=RoundArmor.VEST;i<=RoundArmor.VEST_HELMET;i++){
            int choice=i;LinearLayout item=row();item.setGravity(Gravity.CENTER_VERTICAL);item.setMinimumHeight(dp(48));
            LinearLayout label=col();
            label.addView(text(RoundArmor.name(i),14,TEXT,BOLD));
            label.addView(text(RoundArmor.description(i),10,MUTED,NORMAL));
            item.addView(label,new LinearLayout.LayoutParams(0,-2,1));gap(item,4);
            TextView buy=button("",false,()->{
                if(game==null)return;
                feedback.setText(game.buyArmor(choice));refresh.run();
            });
            buy.setTextSize(12);buy.setPadding(dp(4),dp(4),dp(4),dp(4));
            armorButtons[i]=buy;item.addView(buy,new LinearLayout.LayoutParams(dp(78),dp(48)));
            armor.addView(item);line(armor);
        }
        LinearLayout orbs=col();
        for(int i=0;i<ORB_NAMES.length;i++){
            final int choice=i;LinearLayout item=row();item.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout names=col();names.addView(text(ORB_NAMES[i],15,TEXT,BOLD));
            TextView count=text("",11,MINT,MONO);counts[i]=count;names.addView(count);
            item.addView(names,new LinearLayout.LayoutParams(0,-2,1));gap(item,4);
            TextView buy=button("",false,()->{
                if(game==null)return;
                feedback.setText(game.buyOrb(choice));refresh.run();
            });
            buy.setTextSize(12);buy.setPadding(dp(4),dp(4),dp(4),dp(4));
            orbButtons[i]=buy;item.addView(buy,new LinearLayout.LayoutParams(dp(82),dp(46)));
            orbs.addView(item);addLabel(orbs,ORB_HELP[i],10,MUTED,NORMAL);gap(orbs,4);line(orbs);
        }
        ScrollView sideScroll=scroll(shopArmorTab?armor:orbs);sideScroll.setVerticalScrollBarEnabled(true);
        fill(side,sideScroll);panes.addView(side,new LinearLayout.LayoutParams(0,-1,1));
        refresh.run();fill(center,panes);
        line(center);gap(center,3);center.addView(feedback);gap(center,3);
        center.addView(button(shopFromPause?"Назад к паузе":"ВЕРНУТЬСЯ В МАТЧ",true,this::closeShop),
            new LinearLayout.LayoutParams(-1,dp(46)));
        fill(shell,center);
        overlay.removeAllViews();overlay.setVisibility(View.VISIBLE);overlay.setClickable(true);
        overlay.setBackgroundColor(BG);overlay.addView(shell,new FrameLayout.LayoutParams(-1,-1));
    }

    public void showRoundResult(int winner,boolean matchOver,int friendlyScore,int enemyScore,String reason){
        runOnUiThread(()->{
            if(game==null||resultOpen)return;
            resultOpen=true;paused=true;screen="result";
            LinearLayout box=modal();boolean won=matchOver?friendlyScore>enemyScore:winner==0,draw=winner==Simulation.DRAW;
            box.addView(eyebrow(matchOver?"МАТЧ ЗАВЕРШЁН":"РАУНД ЗАВЕРШЁН",draw?MUTED:won?MINT:RUST));gap(box,5);
            addLabel(box,matchOver?(won?"Победа в матче":"Матч проигран"):(draw?"Ничья":won?"Раунд наш":"Раунд соперника"),25,TEXT,BOLD);gap(box,8);
            if(reason!=null&&!reason.trim().isEmpty()){addLabel(box,reason,13,MUTED,NORMAL);gap(box,9);}
            LinearLayout score=row();panel(score,PANEL2,LINE);score.setGravity(Gravity.CENTER);score.setPadding(dp(12),dp(5),dp(12),dp(5));
            TextView ours=text(TeamBrand.name(0)+" "+friendlyScore,18,TeamBrand.RED,MONO);ours.setGravity(Gravity.CENTER);
            score.addView(ours,new LinearLayout.LayoutParams(0,dp(34),1));score.addView(text(":",20,MUTED,MONO));
            TextView theirs=text(enemyScore+" "+TeamBrand.name(1),18,TeamBrand.BLUE,MONO);theirs.setGravity(Gravity.CENTER);
            score.addView(theirs,new LinearLayout.LayoutParams(0,dp(34),1));box.addView(score);gap(box,7);
            if(!matchOver){addLabel(box,"Кредиты: "+game.credits()+"  ·  Снабжение откроется в начале раунда",11,AMBER,NORMAL);gap(box,8);}
            LinearLayout actions=row();
            actions.addView(button(matchOver?"Играть снова":"Следующий раунд",true,()->{
                if(matchOver){startGame();return;}
                resultOpen=false;paused=false;screen="game";overlay.removeAllViews();overlay.setVisibility(View.GONE);hideBars();
                if(game!=null)game.nextRound();
            }),new LinearLayout.LayoutParams(0,dp(45),1.25f));gap(actions,6);
            actions.addView(button("В меню",false,this::exitToHome),new LinearLayout.LayoutParams(0,dp(45),.75f));
            box.addView(actions);
        });
    }

    private static final class Crest extends View{
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Crest(MainActivity a){super(a);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        @Override protected void onDraw(Canvas c){
            c.save();c.scale(getWidth()/32f,getHeight()/32f);
            p.setStyle(Paint.Style.FILL);p.setColor(0xff183c3c);c.drawRoundRect(0,0,32,32,6,6,p);
            p.setColor(MINT);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f);
            c.drawRoundRect(3.2f,3.2f,28.8f,28.8f,4,4,p);
            Path b=new Path();b.moveTo(16,6.8f);b.lineTo(24.1f,11.4f);b.lineTo(24.1f,20.5f);b.lineTo(16,25.2f);b.lineTo(7.9f,20.5f);b.lineTo(7.9f,11.4f);b.close();c.drawPath(b,p);
            p.setColor(AMBER);c.drawLine(13,16,19,16,p);c.drawLine(16,13,16,19,p);
            p.setStyle(Paint.Style.FILL);c.restore();
        }
    }

    private static final class MapPreview extends View{
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private MapData map;private final boolean hero;private final int mode;
        MapPreview(MainActivity a,MapData map,boolean hero){super(a);this.map=map;this.hero=hero;this.mode=a.settings.mode;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        void select(MapData value){if(map!=value){map=value;invalidate();}}
        private static int rgba(float[] v,int alpha,float factor){
            return Color.argb(alpha,Math.min(255,(int)(v[0]*255*factor)),Math.min(255,(int)(v[1]*255*factor)),Math.min(255,(int)(v[2]*255*factor)));
        }
        @Override protected void onDraw(Canvas c){
            float w=getWidth(),h=getHeight();
            if(w<=2||h<=2)return;
            p.setColor(0xff0d1d25);c.drawRect(0,0,w,h,p);
            p.setColor(0x1d7acbb8);p.setStrokeWidth(1);
            for(float q=0;q<w+h;q+=18)c.drawLine(q,0,q-h,h,p);
            float s=Math.min((w-8)/map.width,(h-7)/map.height)*(hero?.82f:1f);
            float x0=hero?w*.72f-map.width*s/2f:(w-map.width*s)/2f;
            float y0=hero?h*.42f-map.height*s/2f:(h-map.height*s)/2f;
            for(int z=0;z<map.height;z++)for(int x=0;x<map.width;x++){
                char t=map.tile(x,z);int color=t=='#'?rgba(map.light,hero?148:255,.34f):t=='o'?rgba(map.accent,hero?168:255,.76f):rgba(map.floor,hero?177:255,1.18f);
                if(t=='A')color=TeamBrand.RED;if(t=='B')color=TeamBrand.BLUE;if(t=='C'&&mode!=1)color=0xffefefd2;
                p.setColor(color);float X=x0+x*s,Y=y0+z*s;
                c.drawRect(X,Y,X+s+.1f,Y+s+.1f,p);
                if(t=='#'||t=='o'){p.setColor(0x26ffffff);c.drawLine(X,Y,X+s,Y,p);}
            }
            if(mode!=MatchMode.DEATHMATCH){
                float centerX=x0+(map.relayX+.5f)*s,centerY=y0+(map.relayZ+.5f)*s;
                float radius=Math.max(2.5f,s*1.1f);
                Path marker=new Path();marker.moveTo(centerX,centerY-radius);marker.lineTo(centerX+radius,centerY);
                marker.lineTo(centerX,centerY+radius);marker.lineTo(centerX-radius,centerY);marker.close();
                p.setColor(0xff172c34);c.drawPath(marker,p);
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(1f,s*.23f));p.setColor(0xfffcf4b0);c.drawPath(marker,p);
                p.setStyle(Paint.Style.FILL);
            }
            if(hero){
                p.setColor(0x44a5eddc);float n=12;
                c.drawLine(w-n-16,n,w-n,n,p);c.drawLine(w-n,n,w-n,n+16,p);
            }
        }
    }

    private static final class WeaponPreview extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int weapon,skin;private final boolean detail,quiet;
        WeaponPreview(MainActivity a,int weapon,int skin,boolean detail,boolean quiet){
            super(a);this.weapon=weapon;this.skin=skin;this.detail=detail;this.quiet=quiet;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
            setContentDescription("Вид сбоку: "+Arsenal.ALL[weapon].name);
        }
        @Override public CharSequence getAccessibilityClassName(){return "android.widget.ImageView";}
        @Override protected void onDraw(Canvas c){
            float w=getWidth(),h=getHeight();if(w<15||h<15)return;
            p.setColor(0xff0c202a);c.drawRect(0,0,w,h,p);
            p.setStrokeWidth(1);p.setColor(0x2868b4ac);for(float x=0;x<w;x+=dpGrid())c.drawLine(x,0,x,h,p);
            for(float y=0;y<h;y+=dpGrid())c.drawLine(0,y,w,y,p);
            p.setColor(0x3e9ee9d5);c.drawLine(w*.25f,h*.48f,w*.75f,h*.48f,p);c.drawLine(w*.5f,0,w*.5f,h,p);
            Arsenal.drawHeldPreview(c,p,weapon,skin,0,0,w,h,detail,quiet);
        }
        private float dpGrid(){return Math.max(12,getWidth()/20f);}
    }
}
