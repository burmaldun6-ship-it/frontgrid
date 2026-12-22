package com.dotstudio.frontgrid;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.*;

/** Landscape field board: real Android controls, independent scroll panes on small-height
 * screens, a stacked fallback on narrow windows, and stable accessible names for input/actions. */
final class LanUi {
    static final int BG=0xff0c1012,PANEL=0xff171d20,DEEP=0xff111719,RIM=0xff414d51,
        PAPER=0xfff3efe7,SOFT=0xffbdc8c8,MINT=0xffa4dbc8,GOLD=0xffefb75f,
        RED=0xffffa193,BLUE=0xff99cdf6,INK=0xff161711;
    static final Typeface HEAD=Typeface.create("sans-serif-condensed",Typeface.BOLD),
        MONO=Typeface.create("monospace",Typeface.BOLD),NORMAL=Typeface.create("sans-serif",Typeface.NORMAL);
    final Activity a;
    LanUi(Activity a){this.a=a;}
    int dp(float v){return Math.round(v*a.getResources().getDisplayMetrics().density);}
    boolean narrow(){return a.getResources().getConfiguration().screenWidthDp<530;}
    GradientDrawable shape(int color,int edge,int radius){
        GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));if(edge!=0)g.setStroke(dp(1),edge);return g;
    }
    LinearLayout col(){LinearLayout l=new LinearLayout(a);l.setOrientation(LinearLayout.VERTICAL);return l;}
    LinearLayout row(){LinearLayout l=new LinearLayout(a);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h));}
    void space(LinearLayout l,int n){
        View v=new View(a);l.addView(v,l.getOrientation()==LinearLayout.HORIZONTAL?lp(n,1):lp(1,n));
        v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    void wide(LinearLayout row,View v,float weight){row.addView(v,new LinearLayout.LayoutParams(0,-2,weight));}
    void border(LinearLayout l){View v=new View(a);v.setBackgroundColor(RIM);l.addView(v,lp(-1,1));}
    void pad(View l,int h,int v){l.setPadding(dp(h),dp(v),dp(h),dp(v));}
    TextView text(String s,float size,int color,Typeface face){
        TextView t=new TextView(a);t.setText(s);t.setTextSize(size);t.setTypeface(face);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);t.setIncludeFontPadding(false);return t;
    }
    TextView label(String s){return text(s,13,SOFT,NORMAL);}
    TextView small(String s){TextView t=text(s,10,MINT,MONO);t.setLetterSpacing(.08f);return t;}
    LinearLayout panel(String eyebrow,String title){
        LinearLayout l=col();l.setBackground(shape(PANEL,RIM,9));pad(l,13,10);
        if(eyebrow!=null){l.addView(small(eyebrow),lp(-1,-2));space(l,4);}
        if(title!=null){l.addView(text(title,21,PAPER,HEAD),lp(-1,-2));space(l,6);}
        return l;
    }
    void dress(Button b,boolean selected){
        b.setSelected(selected);b.setTextColor(selected?INK:PAPER);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x447f9991),shape(selected?GOLD:0xff263035,selected?GOLD:RIM,6),shape(Color.WHITE,0,6)));
    }
    Button button(String text,String desc,boolean selected,Runnable fn){
        Button b=new Button(a);b.setStateListAnimator(null);b.setAllCaps(false);b.setTypeface(HEAD);b.setTextSize(15);
        b.setText(text);b.setContentDescription(desc==null?text:desc);b.setGravity(Gravity.CENTER);b.setIncludeFontPadding(false);
        b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(dp(44));b.setMinimumHeight(dp(44));pad(b,8,6);
        dress(b,selected);b.setOnClickListener(v->fn.run());return b;
    }
    void enable(View b,boolean yes){if(b!=null&&b.isEnabled()!=yes){b.setEnabled(yes);b.setAlpha(yes?1f:.46f);}}
    EditText field(LinearLayout l,String title,String desc,String hint,String value,int type,int length){
        TextView label=text(title,12,SOFT,HEAD);l.addView(label,lp(-1,-2));space(l,3);
        EditText e=new EditText(a);e.setSingleLine(true);e.setTextColor(PAPER);e.setHintTextColor(0xffa4b0b1);e.setTextSize(16);
        e.setInputType(type);e.setSingleLine(true);e.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI|EditorInfo.IME_ACTION_DONE);
        e.setSaveEnabled(false);e.setTypeface((type&InputType.TYPE_TEXT_VARIATION_PASSWORD)!=0?MONO:NORMAL);
        e.setId(View.generateViewId());e.setContentDescription(desc);label.setLabelFor(e.getId());e.setHint(hint);e.setText(value);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(length)});
        e.setBackground(shape(DEEP,RIM,5));pad(e,9,6);e.setMinHeight(dp(42));l.addView(e,lp(-1,-2));return e;
    }
    ScrollView scroll(View v){ScrollView s=new ScrollView(a);s.setFillViewport(false);s.setClipToPadding(false);s.addView(v,new ScrollView.LayoutParams(-1,-2));return s;}
    View panes(View left,View right){
        if(narrow()){LinearLayout p=col();pad(p,10,8);p.addView(left,lp(-1,-2));space(p,8);p.addView(right,lp(-1,-2));return scroll(p);}
        LinearLayout p=row();p.setGravity(Gravity.TOP);pad(p,12,8);
        p.addView(scroll(left),new LinearLayout.LayoutParams(0,-1,1));space(p,9);p.addView(scroll(right),new LinearLayout.LayoutParams(0,-1,1));return p;
    }
    void frame(String title,String tag,Runnable back,View body,View footer){
        LinearLayout root=col();root.setBackgroundColor(BG);
        // Initial focus belongs to the page, not the first input. Fields never reset during polling.
        root.setFocusableInTouchMode(true);root.requestFocus();
        LinearLayout bar=row();pad(bar,12,2);bar.setMinimumHeight(dp(45));
        Button exit=button("‹  Назад","Назад",false,back);bar.addView(exit,lp(-2,-2));space(bar,12);
        wide(bar,text(title,narrow()?19:23,PAPER,HEAD),1);
        if(!narrow())bar.addView(small(tag),lp(-2,-2));
        root.addView(bar,lp(-1,-2));border(root);
        root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        if(footer!=null){border(root);root.addView(footer,lp(-1,-2));}
        a.setContentView(root);
    }
    LinearLayout footer(){LinearLayout bar=row();bar.setBackgroundColor(DEEP);pad(bar,12,4);return bar;}
    void pair(LinearLayout row,View left,View right){wide(row,left,1);space(row,6);wide(row,right,1);}
    static void set(TextView t,String value){if(t!=null&&!value.contentEquals(t.getText()))t.setText(value);}
}
