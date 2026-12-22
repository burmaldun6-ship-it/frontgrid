package com.dotstudio.frontgrid;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import static com.dotstudio.frontgrid.TouchLayout.*;

/** A detached draft. Its fixed inspector/exit controls are outside the editable viewport,
 * even when a user puts every gameplay control on the same spot. Back cancels the draft. */
final class TouchEditor extends LinearLayout {
    private static final int PAPER=0xff0d171d,PANEL=0xff18262d, FIELD=0xff16272e,
        GRID=0xff294047, TEXT=0xffedf5f2, MUTED=0xffa4bbb9, MINT=0xff95e6ce, AMBER=0xffffc274;
    private static final Typeface HEAD=Typeface.create("sans-serif-condensed",Typeface.BOLD),
        MONO=Typeface.create("monospace",Typeface.BOLD);
    private final TouchLayout layout;
    private final Settings settings;
    private final Stage stage;
    private final Spinner select;
    private final SeekBar size,alpha;
    private final TextView sizeLabel,alphaLabel,coords;
    private final int[] safe=new int[4];
    private final float density;
    private int selected=MOVE;
    private boolean syncing;
    TouchEditor(Context ctx,Settings settings,Runnable done,Runnable cancel){
        super(ctx);this.settings=settings;density=getResources().getDisplayMetrics().density;
        layout=new TouchLayout(ctx);setOrientation(HORIZONTAL);setBackgroundColor(PAPER);
        stage=new Stage(ctx);addView(stage,new LayoutParams(0,-1,1));
        View divider=new View(ctx);divider.setBackgroundColor(GRID);addView(divider,new LayoutParams(dp(1),-1));
        LinearLayout inspector=new LinearLayout(ctx);inspector.setOrientation(VERTICAL);inspector.setBackgroundColor(PANEL);
        inspector.setPadding(dp(9),dp(5),dp(9),dp(6));
        float screen=getResources().getConfiguration().screenWidthDp;
        int panel=dp(Math.max(144,Math.min(236,screen*.30f)));
        addView(inspector,new LayoutParams(panel,-1));
        ScrollView scroll=new ScrollView(ctx);scroll.setFillViewport(false);inspector.addView(scroll,new LayoutParams(-1,0,1));
        LinearLayout tools=new LinearLayout(ctx);tools.setOrientation(VERTICAL);scroll.addView(tools);
        tools.addView(label("РАСКЛАДКА УПРАВЛЕНИЯ",11,AMBER,MONO));
        select=new Spinner(ctx,Spinner.MODE_DROPDOWN);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(ctx,android.R.layout.simple_spinner_item,NAMES);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);select.setAdapter(adapter);
        select.setPopupBackgroundDrawable(shape(0xff263940,0));select.setContentDescription("Выбор элемента управления");
        tools.addView(select,new LayoutParams(-1,dp(43)));
        coords=label("",11,MUTED,MONO);tools.addView(coords);
        LinearLayout nudge=new LinearLayout(ctx);tools.addView(nudge);
        String[] glyph={"←","↑","↓","→"},desc={"Левее","Выше","Ниже","Правее"};
        int[] ox={-1,0,0,1},oy={0,-1,1,0};
        for(int i=0;i<4;i++){
            final int q=i;Button b=button(glyph[i],false,()->nudge(ox[q],oy[q]));
            b.setContentDescription(desc[i]);nudge.addView(b,new LayoutParams(0,dp(36),1));
        }
        sizeLabel=label("",13,TEXT,HEAD);tools.addView(sizeLabel);
        size=new SeekBar(ctx);size.setMax(MAX_SIZE-MIN_SIZE);size.setContentDescription("Размер выбранного элемента");
        tools.addView(size,new LayoutParams(-1,dp(29)));
        alphaLabel=label("",13,TEXT,HEAD);tools.addView(alphaLabel);
        alpha=new SeekBar(ctx);alpha.setMax(100-MIN_ALPHA);alpha.setContentDescription("Непрозрачность выбранного элемента");
        tools.addView(alpha,new LayoutParams(-1,dp(29)));
        tools.addView(button("Сбросить элемент",false,()->{layout.reset(selected);sync();}),new LayoutParams(-1,dp(39)));
        tools.addView(button("Сбросить всю раскладку",false,()->{layout.resetAll();sync();}),new LayoutParams(-1,dp(39)));
        tools.addView(label("Сброс применяется после сохранения.",11,MUTED,Typeface.DEFAULT));
        LinearLayout actions=new LinearLayout(ctx);
        actions.setPadding(0,dp(3),0,0);inspector.addView(actions,new LayoutParams(-1,dp(46)));
        actions.addView(button("Отмена",false,cancel),new LayoutParams(0,-1,.86f));
        View space=new View(ctx);actions.addView(space,new LayoutParams(dp(3),1));
        actions.addView(button("Сохранить",true,()->{layout.store();done.run();}),new LayoutParams(0,-1,1.14f));
        select.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            @Override public void onItemSelected(AdapterView<?> p,View v,int pos,long id){if(!syncing&&pos!=selected)choose(pos);}
            @Override public void onNothingSelected(AdapterView<?> p){}
        });
        bind(size,true);bind(alpha,false);sync();
    }
    private int dp(float v){return Math.round(v*density);}
    private GradientDrawable shape(int color,int edge){
        GradientDrawable s=new GradientDrawable();s.setColor(color);s.setCornerRadius(dp(5));if(edge!=0)s.setStroke(dp(1),edge);return s;
    }
    private TextView label(String t,int sp,int color,Typeface font){
        TextView v=new TextView(getContext());v.setText(t);v.setTextColor(color);v.setTextSize(sp);v.setTypeface(font);
        v.setPadding(0,dp(3),0,dp(2));return v;
    }
    private Button button(String t,boolean save,Runnable cb){
        Button b=new Button(getContext());b.setAllCaps(false);b.setText(t);b.setTextSize(13);b.setTypeface(HEAD);
        b.setSingleLine(true);b.setGravity(Gravity.CENTER);b.setPadding(dp(2),0,dp(2),0);
        b.setTextColor(save?PAPER:TEXT);b.setMinimumWidth(0);b.setMinWidth(0);b.setMinimumHeight(0);b.setMinHeight(0);
        b.setBackground(new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(0x33ffffff),
            shape(save?AMBER:0xff24363d,save?0:0xff486161),null));b.setOnClickListener(v->cb.run());return b;
    }
    private void bind(SeekBar b,boolean sizing){b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
        public void onStartTrackingTouch(SeekBar s){}
        public void onStopTrackingTouch(SeekBar s){}
        public void onProgressChanged(SeekBar s,int progress,boolean user){
            if(syncing||!user)return;
            if(sizing)layout.size(selected,progress+MIN_SIZE);else layout.opacity(selected,progress+MIN_ALPHA);
            updateLabels();stage.invalidate();
        }
    });}
    private void choose(int i){selected=i;sync();}
    private void sync(){
        syncing=true;select.setSelection(selected);size.setProgress(Math.round(layout.factor[selected]*100)-MIN_SIZE);
        alpha.setProgress(Math.round(layout.alpha[selected]*100)-MIN_ALPHA);updateLabels();syncing=false;stage.invalidate();
    }
    private void updateLabels(){
        int pct=Math.round(layout.alpha[selected]*100);
        sizeLabel.setText("Размер: "+Math.round(layout.factor[selected]*100)+"%");
        alphaLabel.setText("Непрозрачность: "+pct+"%");
        if(layout.w>0){
            String position="X "+Math.round(100*layout.x[selected]/layout.w)+"%   Y "+Math.round(100*layout.y[selected]/layout.h)+"%";
            coords.setText(position);stage.setContentDescription("Поле раскладки. "+NAMES[selected]+". "+position+". Стрелки сдвигают элемент.");
        }
    }
    private void nudge(int dx,int dy){
        if(layout.w<=0)return;
        layout.move(selected,layout.x[selected]+dx*layout.w*.01f,layout.y[selected]+dy*layout.h*.01f);
        updateLabels();stage.invalidate();
    }
    @Override public WindowInsets onApplyWindowInsets(WindowInsets wi){
        TouchSafeInsets.read(this,wi,safe);setPadding(safe[0],safe[1],safe[2],safe[3]);if(stage!=null)stage.requestLayout();
        return super.onApplyWindowInsets(wi);
    }
    @Override protected void onLayout(boolean ch,int l,int t,int r,int b){super.onLayout(ch,l,t,r,b);stage.metrics();updateLabels();}
    private final class Stage extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final HudGlyph glyph=new HudGlyph();
        private float viewScale=1,originX,originY,offX,offY;
        private int pointer=-1;
        Stage(Context c){super(c);setFocusable(true);}
        void metrics(){
            float width=TouchEditor.this.getWidth(),height=TouchEditor.this.getHeight();
            if(width<=1||height<=1||getWidth()<=1||getHeight()<=1)return;
            float s=TouchLayout.hudScale(width,height),w=width/s,h=height/s;
            MapData map=ArenaSelection.at(settings.mapIndex);
            float mini=settings.minimap?38+(float)Math.ceil(map.height*Math.min(109f/map.width,99f/map.height)):
                Math.max(41f,48f*density/s);
            layout.frame(w,h,safe[0]/s,safe[1]/s,safe[2]/s,safe[3]/s,mini,
                Math.min(w*.24f,Math.max(100f,48*density/s)),Math.min(h*.22f,Math.max(66f,48*density/s)),48f*density/s);
            float g=dp(8),top=dp(30),bot=dp(31);
            viewScale=Math.max(.02f,Math.min((getWidth()-g*2)/w,(getHeight()-top-bot)/h));
            originX=(getWidth()-w*viewScale)*.5f;originY=top+(getHeight()-top-bot-h*viewScale)*.5f;
            invalidate();
        }
        private void ink(int color,float stroke){
            p.setColor(color);p.setStyle(stroke==0?Paint.Style.FILL:Paint.Style.STROKE);p.setStrokeWidth(stroke);
        }
        private void write(Canvas c,String t,float x,float y,float sp,int color,Paint.Align a,Typeface f){
            ink(color,0);p.setTextAlign(a);p.setTextSize(sp);p.setTypeface(f);c.drawText(t,x,y,p);
        }
        private void frame(Canvas c,float x,float y,float rx,float ry,boolean square,int color,float weight){
            ink(color,weight);
            if(square)c.drawRoundRect(x-rx,y-ry,x+rx,y+ry,7,7,p);else c.drawOval(x-rx,y-ry,x+rx,y+ry,p);
        }
        @Override public void onDraw(Canvas c){
            c.drawColor(PAPER);
            if(layout.w<=0||viewScale<=0)return;
            write(c,"ПОЛЕ МАТЧА",dp(10),dp(19),dp(11),MINT,Paint.Align.LEFT,MONO);
            float w=layout.w,h=layout.h,mx=w*.5f,my=h*.5f;
            c.save();c.translate(originX,originY);c.scale(viewScale,viewScale);c.clipRect(0,0,w,h);
            ink(FIELD,0);c.drawRect(0,0,w,h,p);
            ink(0xff1e353c,0);c.drawRect(0,0,w,h*.48f,p);
            ink(GRID,1.5f);c.drawLine(0,h*.48f,w,h*.48f,p);
            for(int i=-3;i<=3;i++)c.drawLine(mx+i*25,h*.48f,mx+i*w*.27f,h,p);
            for(float q:new float[]{.55f,.65f,.82f})c.drawLine(0,h*q,w,h*q,p);
            ink(0xff496067,1.7f);c.drawRect(layout.left,layout.top,layout.right,layout.bottom,p);
            ink(0xff758584,1.8f);c.drawLine(mx-13,my,mx-4,my,p);c.drawLine(mx+4,my,mx+13,my,p);
            c.drawLine(mx,my-13,mx,my-4,p);c.drawLine(mx,my+4,mx,my+13,p);
            if(selected==LOOK){
                float rx=layout.halfX[LOOK]*layout.actual[LOOK],ry=layout.halfY[LOOK]*layout.actual[LOOK];
                frame(c,layout.x[LOOK],layout.y[LOOK],rx,ry,true,0x2495e6ce,0);
                frame(c,layout.x[LOOK],layout.y[LOOK],rx-1,ry-1,true,MINT,2);
            }
            for(int i=0;i<COUNT;i++)if(i!=LOOK&&i!=selected)drawAction(c,i,false);
            if(selected!=LOOK)drawAction(c,selected,true);else{
                glyph.draw(c,LOOK,layout.x[LOOK],layout.y[LOOK]-21,32,MINT);
            }
            c.restore();
            write(c,"Перетащите элемент или выберите его из списка.",dp(10),getHeight()-dp(10),
                Math.min(dp(12),getWidth()/26f),MUTED,Paint.Align.LEFT,Typeface.DEFAULT);
        }
        private void drawAction(Canvas c,int i,boolean chosen){
            float x=layout.x[i],y=layout.y[i],rx=layout.halfX[i]*layout.actual[i],ry=layout.halfY[i]*layout.actual[i];
            int a=Math.round(255*layout.alpha[i]),tone=chosen?AMBER:conditional(i)?0xff93a7aa:MINT;
            int edge=(a<<24)|(tone&0xffffff),fill=(Math.round(a*(chosen?.9f:.70f))<<24)|(chosen?0x433322:conditional(i)?0x17272d:0x203b3f);
            frame(c,x,y,rx,ry,rect(i),fill,0);
            frame(c,x,y,Math.max(1,rx-1),Math.max(1,ry-1),rect(i),edge,chosen?2.7f:1.55f);
            float d=TouchLayout.glyphSize(i)*layout.actual[i];
            glyph.draw(c,i,x,y,d,chosen?AMBER:(a<<24)|0xd9e8e4,
                i==HAND&&settings.leftWeaponHand,false);
            if(chosen){
                // Selection remains legible while testing 15% opacity.
                float l=Math.max(2,Math.min(9,rx*.26f));
                ink(AMBER,2.4f);
                for(int sx=-1;sx<=1;sx+=2)for(int sy=-1;sy<=1;sy+=2){
                    float ex=x+sx*rx,ey=y+sy*ry;
                    c.drawLine(ex,ey,ex-sx*l,ey,p);c.drawLine(ex,ey,ex,ey-sy*l,p);
                }
            }
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            int act=e.getActionMasked(),i=e.getActionIndex();
            if(act==MotionEvent.ACTION_DOWN){
                float x=(e.getX(i)-originX)/viewScale,y=(e.getY(i)-originY)/viewScale;
                if(x<0||y<0||x>layout.w||y>layout.h)return true;
                int pick=layout.pick(((1<<COUNT)-1)&~(1<<LOOK),x,y);
                if(selected!=LOOK&&layout.hit(selected,x,y))pick=selected;
                if(pick<0&&layout.hit(LOOK,x,y))pick=LOOK;
                if(pick>=0){choose(pick);pointer=e.getPointerId(i);offX=x-layout.x[pick];offY=y-layout.y[pick];requestFocus();}
                return true;
            }
            if(act==MotionEvent.ACTION_MOVE&&pointer>=0){
                int j=e.findPointerIndex(pointer);if(j<0){pointer=-1;return true;}
                layout.move(selected,(e.getX(j)-originX)/viewScale-offX,(e.getY(j)-originY)/viewScale-offY);updateLabels();invalidate();return true;
            }
            if(act==MotionEvent.ACTION_CANCEL||((act==MotionEvent.ACTION_UP||act==MotionEvent.ACTION_POINTER_UP)&&e.getPointerId(i)==pointer)){
                pointer=-1;if(act==MotionEvent.ACTION_UP)performClick();return true;
            }
            return true;
        }
        @Override public boolean performClick(){super.performClick();return true;}
        @Override public boolean onKeyDown(int k,KeyEvent e){
            if(k==KeyEvent.KEYCODE_DPAD_LEFT)nudge(-1,0);else if(k==KeyEvent.KEYCODE_DPAD_RIGHT)nudge(1,0);
            else if(k==KeyEvent.KEYCODE_DPAD_UP)nudge(0,-1);else if(k==KeyEvent.KEYCODE_DPAD_DOWN)nudge(0,1);
            else return super.onKeyDown(k,e);return true;
        }
    }
}
