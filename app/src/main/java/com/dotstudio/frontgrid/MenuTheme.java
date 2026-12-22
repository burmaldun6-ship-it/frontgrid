package com.dotstudio.frontgrid;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Native launch board. The field plate is decorative; match state and every action remain native
 * focusable controls with text. Only the home screen uses this palette and illustration.
 */
final class MenuTheme {
    static final int COAL=0xff0c0e10, BAR=0xff101316, PANEL=0xff15191d, CONTROL=0xff20262b;
    static final int BORDER=0xff41494d, RULE=0xff333b3f, FOCUS=0xffedf5ed;
    static final int PAPER=0xfff0eee7, SECONDARY=0xffb4bec0, MINT=0xff9fdbc9, AMBER=0xffedb45f;
    static final int BUTTON_INK=0xff18130d, BUTTON_KEYLINE=0xff697478;
    private static final int WRAP=LinearLayout.LayoutParams.WRAP_CONTENT, FILL=LinearLayout.LayoutParams.MATCH_PARENT;
    private static final Typeface WIDE=Typeface.create("sans-serif-condensed",Typeface.BOLD);
    private static final Typeface MONO=Typeface.create("monospace",Typeface.BOLD);
    private static final Typeface NORMAL=Typeface.create("sans-serif",Typeface.NORMAL);

    private final Context c;
    private final float density,fontScale;
    private final int widthDp,heightDp,margin;

    MenuTheme(Context c,int margin){
        this.c=c;this.margin=margin;
        density=c.getResources().getDisplayMetrics().density;
        widthDp=c.getResources().getConfiguration().screenWidthDp;
        heightDp=c.getResources().getConfiguration().screenHeightDp;
        fontScale=c.getResources().getConfiguration().fontScale;
    }

    View board(Settings s,Runnable bots,Runnable play,Runnable maps,Runnable mode,Runnable arsenal,Runnable settings,Runnable lan){
        final int mapSlot=ArenaSelection.clamp(s.mapIndex);
        final MapData map=ArenaSelection.at(mapSlot);
        final MatchRoster roster=s.roster();
        LinearLayout shell=col();
        shell.setBackgroundColor(COAL);
        shell.addView(toolbar(roster,lan),lp(FILL,WRAP));rule(shell,RULE);
        LinearLayout board= widthDp < 510 ? col() : row();
        board.setPadding(dp(margin),dp(margin),dp(margin),dp(margin));

        // At usual landscape sizes the launch brief and navigation sit next to each other.
        // Very narrow windows reflow vertically; scroll also keeps all controls reachable at large fonts.
        boolean stacked=board.getOrientation()==LinearLayout.VERTICAL;
        LinearLayout briefing=col();
        briefing.setBackground(shape(PANEL,BORDER,8));
        briefing.setClipToOutline(true);
        MapPlate plate=new MapPlate(c,map,mapSlot,s.mode,(heightDp<310?97:heightDp<375?112:heightDp<420?132:156)*density);
        briefing.addView(plate,new LinearLayout.LayoutParams(FILL,WRAP,1));
        rule(briefing,RULE);
        LinearLayout mission=col();
        mission.setPadding(dp(13),dp(10),dp(13),dp(9));
        mission.addView(label("РЕЖИМ МАТЧА  ›",10,AMBER,MONO,.085f));
        String modeName=MatchPresentation.name(s.mode);
        mission.addView(label(modeName,fontScale>1.3f?21:26,PAPER,WIDE,.005f));
        String objectiveText=MatchPresentation.homeObjective(s.mode,s.flagSeconds);
        mission.addView(label(objectiveText,12,SECONDARY,NORMAL,0),lp(FILL,WRAP));
        mission.setMinimumHeight(dp(64));
        mission.setContentDescription("Режим: "+modeName+". "+objectiveText+". Открыть выбор режима.");
        if(Build.VERSION.SDK_INT>=28)mission.setScreenReaderFocusable(true);
        dress(mission,PANEL,0,FOCUS,0,mode);
        briefing.addView(mission,lp(FILL,WRAP));

        // Natural text height and 48dp minimum targets are retained, including when settings/font grow.
        boolean slim=heightDp<370&&widthDp>=625&&fontScale<=1.3f;
        LinearLayout actions=slim?row():col();
        actions.setGravity(Gravity.CENTER_VERTICAL);
        actions.setPadding(dp(12),0,dp(12),dp(12));
        TextView setup=action("Боты: "+roster.botCount+"  ·  "+roster.sizeLabel()+"\n"+
            (roster.solo?"Соло  ·  ":"")+s.difficultyLabel(),false,bots);
        setup.setContentDescription("Состав матча. "+roster.formatLabel()+", "+roster.sizeLabel()+
            ", "+MatchRoster.botLabel(roster.botCount)+". Сложность: "+s.difficultyLabel()+".");
        TextView start=action("НАЧАТЬ МАТЧ",true,play);
        actions.addView(setup,slim?new LinearLayout.LayoutParams(0,WRAP,1.12f):lp(FILL,WRAP));
        space(actions,6);
        actions.addView(start,slim?new LinearLayout.LayoutParams(0,WRAP,1):lp(FILL,WRAP));
        briefing.addView(actions,lp(FILL,WRAP));
        if(stacked)board.addView(briefing,lp(FILL,WRAP));
        else board.addView(briefing,new LinearLayout.LayoutParams(0,FILL,1.43f));
        space(board,11);

        LinearLayout nav=col();nav.setBackground(shape(PANEL,BORDER,8));nav.setClipToOutline(true);
        TextView sub=label("ПОДГОТОВКА К МАТЧУ",10,SECONDARY,MONO,.090f);
        sub.setPadding(dp(13),dp(10),dp(11),dp(9));nav.addView(sub,lp(FILL,WRAP));rule(nav,RULE);
        entry(nav,1,"АРЕНА",map.name,"Выбрать карту",maps);rule(nav,RULE);
        Arsenal.Weapon w=Arsenal.ALL[s.weaponIndex];
        entry(nav,2,"АРСЕНАЛ",w.name,w.skins[s.getSkin(s.weaponIndex)].name,arsenal);rule(nav,RULE);
        entry(nav,3,"НАСТРОЙКИ","Графика и управление",s.qualityLabel(),settings);
        if(stacked)board.addView(nav,lp(FILL,WRAP));
        else board.addView(nav,new LinearLayout.LayoutParams(0,FILL,1f));

        ScrollView scroll=new ScrollView(c);
        scroll.setFillViewport(!stacked);scroll.setClipToPadding(false);scroll.setVerticalScrollBarEnabled(false);
        scroll.setBackgroundColor(COAL);
        scroll.addView(board,new ScrollView.LayoutParams(FILL,WRAP));
        shell.addView(scroll,new LinearLayout.LayoutParams(FILL,0,1));
        return shell;
    }

    private View toolbar(MatchRoster roster,Runnable lan){
        LinearLayout bar=row();
        bar.setGravity(Gravity.CENTER_VERTICAL);bar.setBackgroundColor(BAR);bar.setMinimumHeight(dp(53));
        bar.setPadding(dp(margin),dp(6),dp(margin),dp(6));
        bar.addView(new Mark(c,0),lp(dp(33),dp(33)));space(bar,10);
        TextView title=label("ФРОНТ: СЕКТОР",widthDp<620?19:24,PAPER,WIDE,.070f);
        if(Build.VERSION.SDK_INT>=28)title.setAccessibilityHeading(true);
        bar.addView(title,new LinearLayout.LayoutParams(0,WRAP,1));
        space(bar,9);
        TextView local=action("ИГРА ПО WI-FI",false,lan);
        local.setContentDescription("Локальная игра по Wi-Fi");
        bar.addView(local,lp(WRAP,WRAP));space(bar,12);
        bar.addView(new Mark(c,4),lp(dp(12),dp(12)));space(bar,5);
        TextView status=label("ОФЛАЙН • "+roster.sizeLabel(),11,MINT,MONO,.025f);
        status.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);bar.addView(status,lp(WRAP,WRAP));
        return bar;
    }

    private TextView action(String title,boolean primary,Runnable perform){
        TextView t=label(title,primary?16:13,primary?BUTTON_INK:PAPER,WIDE,primary?.048f:.014f);
        t.setGravity(Gravity.CENTER);t.setMinimumHeight(dp(48));t.setPadding(dp(9),dp(8),dp(9),dp(8));
        dress(t,primary?AMBER:CONTROL,primary?AMBER:BUTTON_KEYLINE,primary?BUTTON_INK:FOCUS,5,perform);
        return t;
    }

    private void entry(LinearLayout list,int kind,String over,String value,String detail,Runnable perform){
        LinearLayout item=row();item.setGravity(Gravity.CENTER_VERTICAL);
        item.setMinimumHeight(dp(60));item.setPadding(dp(11),dp(7),dp(11),dp(7));
        dress(item,PANEL,0,FOCUS,0,perform);
        if(Build.VERSION.SDK_INT>=28)item.setScreenReaderFocusable(true);
        item.setContentDescription(over+", "+value+", "+detail);
        item.addView(new Mark(c,kind),lp(dp(29),dp(29)));space(item,8);
        LinearLayout copy=col();
        copy.addView(label(over,10,SECONDARY,MONO,.075f));
        TextView main=label(value,19,PAPER,WIDE,.010f);
        copy.addView(main,lp(FILL,WRAP));
        copy.addView(label(detail,11,SECONDARY,NORMAL,0),lp(FILL,WRAP));
        item.addView(copy,new LinearLayout.LayoutParams(0,WRAP,1));space(item,6);
        item.addView(new Mark(c,5),lp(dp(14),dp(14)));
        list.addView(item,new LinearLayout.LayoutParams(FILL,WRAP,1));
    }

    private TextView label(String t,int size,int color,Typeface style,float space){
        TextView v=new TextView(c);
        v.setText(t);v.setTextSize(size);v.setTextColor(color);v.setTypeface(style);
        v.setGravity(Gravity.CENTER_VERTICAL);
        // Keep ascenders and descenders safe with accessibility fonts and Cyrillic.
        v.setIncludeFontPadding(true);v.setLetterSpacing(space);return v;
    }
    private int dp(float v){return Math.round(v*density);}
    private static LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w,h);}
    private LinearLayout col(){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.HORIZONTAL);return l;}
    private GradientDrawable shape(int color,int edge,int r){return shape(color,edge,r,1);}
    private GradientDrawable shape(int color,int edge,int r,int width){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(r));
        if(edge!=0)d.setStroke(Math.max(1,dp(width)),edge);return d;
    }
    private void rule(LinearLayout group,int color){
        View rule=new View(c);rule.setBackgroundColor(color);group.addView(rule,lp(FILL,Math.max(1,dp(1))));
    }
    private void space(LinearLayout group,int d){
        boolean horizontal=group.getOrientation()==LinearLayout.HORIZONTAL;
        group.addView(new View(c),lp(horizontal?dp(d):1,horizontal?1:dp(d)));
    }
    private void dress(View v,int base,int edge,int focusEdge,int r,Runnable perform){
        StateListDrawable states=new StateListDrawable();
        Drawable focused=shape(base==AMBER?0xfff6cd88:CONTROL,focusEdge,r,2);
        states.addState(new int[]{android.R.attr.state_focused},focused);
        states.addState(new int[]{},shape(base,edge,r));
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(base==AMBER?0x301d1005:0x26ffffff),
            states,shape(0xffffffff,0,r)));
        v.setOnClickListener(clicked->perform.run());v.setFocusable(true);
        v.setAccessibilityDelegate(new View.AccessibilityDelegate(){
            @Override public void onInitializeAccessibilityNodeInfo(View host,AccessibilityNodeInfo info){
                super.onInitializeAccessibilityNodeInfo(host,info);
                info.setClassName("android.widget.Button");
            }
        });
    }

    private static final class Mark extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path=new Path();
        private final int kind;
        Mark(Context c,int kind){super(c);this.kind=kind;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        private void polygon(Canvas c,boolean fill,float... xy){
            path.reset();path.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)path.lineTo(xy[i],xy[i+1]);
            if(fill)path.close();c.drawPath(path,p);
        }
        @Override protected void onDraw(Canvas c){
            c.save();c.scale(getWidth()/32f,getHeight()/32f);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(MINT);
            if(kind==0){
                p.setStyle(Paint.Style.FILL);p.setColor(0xff252b2e);
                polygon(c,true,1,1,25,1,31,7,31,31,7,31,1,25);
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.15f);p.setColor(0xff657172);
                polygon(c,true,1,1,25,1,31,7,31,31,7,31,1,25);
                p.setColor(PAPER);p.setStrokeWidth(2.05f);
                polygon(c,false,8,7.5f,22,7.5f,25,10.5f);
                polygon(c,false,23.5f,24.5f,10,24.5f,7,21.5f,7,15);
                p.setStyle(Paint.Style.FILL);p.setColor(AMBER);polygon(c,true,16,11,21,16,16,21,11,16);
            }else if(kind==1){
                polygon(c,true,5,8,12,5,20,8,27,5,27,24,20,27,12,24,5,27);
                c.drawLine(12,5,12,24,p);c.drawLine(20,8,20,27,p);
            }else if(kind==2){
                p.setColor(0xffc5b598);c.drawRoundRect(5,9,27,25,2,2,p);c.drawLine(5,14,27,14,p);
                c.drawLine(13,9,13,6,p);c.drawLine(19,9,19,6,p);
                c.drawLine(13,19,19,19,p);
            }else if(kind==3){
                p.setColor(0xffacb7bd);
                for(int i=0;i<3;i++){float y=7+9*i,x=i==1?13:21-i*2;
                    c.drawLine(5,y,x-5,y,p);c.drawLine(x+5,y,27,y,p);c.drawCircle(x,y,3.8f,p);}
            }else if(kind==4){
                p.setStyle(Paint.Style.FILL);polygon(c,true,16,5,27,16,16,27,5,16);
            }else{
                p.setColor(SECONDARY);p.setStrokeWidth(2.55f);
                polygon(c,false,11,7,20,16,11,25);
            }
            c.restore();
        }
    }

    /** Mask from the authored map, not a decorative generic grid. A/B flags and objective are distinct marks. */
    private static final class MapPlate extends View {
        private static final int FIELD=0xff0e1216, FRAME=0xff39454a, GRID=0xff20282e, GROUND=0xff435050,
            ROCK=0xff232c30, COVER=0xff656e69, EDGE=0xff566260, ZONE=0xffa1afac;
        private final MapData map;
        private final int index, mode;
        private final float minHeight;
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path=new Path();
        private final float density;

        MapPlate(Context c,MapData map,int index,int mode,float minHeight){
            super(c);this.map=map;this.index=index;this.mode=mode;this.minHeight=minHeight;
            density=c.getResources().getDisplayMetrics().density;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        @Override protected void onMeasure(int widthSpec,int heightSpec){
            setMeasuredDimension(MeasureSpec.getSize(widthSpec),resolveSize(Math.round(minHeight),heightSpec));
        }
        private void drawCopy(Canvas c,String s,float x,float y,float sp,int color){
            p.setStyle(Paint.Style.FILL);p.setTypeface(MONO);p.setTextSize(sp*density);p.setColor(color);
            c.drawText(s,x,y,p);
        }
        @Override protected void onDraw(Canvas c){
            float w=getWidth(), h=getHeight();
            if(w<30||h<22)return;
            p.setStyle(Paint.Style.FILL);p.setColor(FIELD);c.drawRect(0,0,w,h,p);
            final float inset=12*density, pad=8*density;
            final boolean legend=w/density>285&&h/density>89;
            final float minX=legend?Math.min(w*.35f,129*density):inset;
            final float minY=legend?pad:22*density;
            final float s=Math.min((w-minX-inset-pad)/map.width,(h-minY-inset)/map.height);
            if(s<=0)return;
            final float l=minX+(w-minX-inset-map.width*s)/2f,t=minY+(h-minY-inset-map.height*s)/2f;
            final float r=l+map.width*s,b=t+map.height*s;
            p.setStrokeWidth(Math.max(1f,density));
            p.setColor(GRID);
            final float guides=Math.max(15*density,4*s);
            for(float x=minX;x<=w-inset;x+=guides)c.drawLine(x,pad,x,h-pad,p);
            for(float y=minY;y<=h-pad;y+=guides)c.drawLine(minX,y,w-inset,y,p);
            p.setColor(FRAME);c.drawRect(l-1,t-1,r+1,b+1,p);
            for(int z=0;z<map.height;z++)for(int x=0;x<map.width;x++){
                char tile=map.tile(x,z);
                int color=tile=='#'?ROCK:tile=='o'?COVER:tile=='A'?TeamBrand.RED:tile=='B'?TeamBrand.BLUE:GROUND;
                p.setColor(color);
                float xx=l+x*s,zz=t+z*s;
                c.drawRect(xx,zz,xx+s+.035f,zz+s+.035f,p);
                if(tile!='#'&&map.tile(x,z-1)=='#'){
                    p.setColor(EDGE);c.drawLine(xx,zz,xx+s,zz,p);
                }
                if(tile!='#'&&map.tile(x-1,z)=='#'){
                    p.setColor(EDGE);c.drawLine(xx,zz,xx,zz+s,p);
                }
            }
            final float markerX=l+(map.relayX+.5f)*s, markerY=t+(map.relayZ+.5f)*s;
            if(mode!=1)diamond(c,markerX,markerY,Math.max(3.2f*density,1.65f*s),AMBER);
            if(legend){
                drawCopy(c,"ПЛАН АРЕНЫ",inset,23*density,10,ZONE);
                drawCopy(c,"0"+(index+1)+" / 0"+MapData.ALL.length,inset,44*density,15,PAPER);
                if(mode!=1)diamond(c,inset+3*density,h-18*density,3.4f*density,AMBER);
                else {p.setColor(TeamBrand.RED);c.drawCircle(inset+3*density,h-18*density,2.1f*density,p);}
                drawCopy(c,MatchPresentation.mapTag(mode),inset+13*density,h-14*density,9,ZONE);
            }else{
                drawCopy(c,"ПЛАН АРЕНЫ  0"+(index+1),inset,18*density,10,ZONE);
            }
        }
        private void diamond(Canvas c,float x,float y,float sz,int color){
            path.reset();path.moveTo(x,y-sz);path.lineTo(x+sz,y);path.lineTo(x,y+sz);path.lineTo(x-sz,y);path.close();
            p.setColor(FIELD);p.setStyle(Paint.Style.FILL);c.drawPath(path,p);
            p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(1f,density));c.drawPath(path,p);
            p.setStyle(Paint.Style.FILL);
        }
    }
}
