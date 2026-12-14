package dev.drift.home;

import android.graphics.*;
import android.widget.TextClock;

/** The date shares the composition axis of the time, including the negative space beside a subject. */
final class DateLine extends TextClock {
    final Home h;
    final Paint line=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint label=new Paint(Paint.ANTI_ALIAS_FLAG);
    int last=-1,axis=-1;
    DateLine(Home home){super(home);h=home;}
    void compose(int style,int alignment,int ink){
        if(last!=style){
            last=style;
            String pattern=style==0?"EEE   d MMM":style==1?"EEEE   ·   MMM d":"EEEE   /   d MMMM";
            setFormat12Hour(pattern);setFormat24Hour(pattern);
            setTextSize(style==0?13:style==1?15:17);
            setTypeface(Typeface.create(Typeface.DEFAULT,style==2?540:400,false));
            setLetterSpacing(style==2?.10f:.055f);
            setMaxLines(1);
            setHorizontallyScrolling(false);
        }
        axis=alignment;
        setTextColor(ink);
        invalidate();
    }
    @Override protected void onDraw(Canvas c){
        if(last<0){super.onDraw(c);return;}
        // TextClock still owns locale, ticks and accessibility. Fit the complete date and rules together.
        String text=getText().toString();
        label.set(getPaint());label.setTextAlign(Paint.Align.LEFT);
        label.setColor(getCurrentTextColor());
        label.setShadowLayer(h.dp(4),0,1,getCurrentTextColor()==Color.WHITE?0x74000000:0x66ffffff);
        float inset=h.dp(last==2?30:6),available=getWidth()-2*inset;
        if(available<=0)return;
        float width=label.measureText(text);
        if(width>available){
            label.setTextSize(label.getTextSize()*available/width);
            width=label.measureText(text);
        }
        float left=axis==0?inset:axis==2?getWidth()-inset-width:(getWidth()-width)*.5f;
        float y=getHeight()*.5f;
        c.save();c.translate(getScrollX(),getScrollY());
        c.drawText(text,left,y-(label.ascent()+label.descent())*.5f,label);
        if(last==2){
            line.setStrokeWidth(h.dp(1));line.setStrokeCap(Paint.Cap.ROUND);
            line.setColor(getCurrentTextColor()==Color.WHITE?h.accent:h.ink);
            c.drawLine(left-h.dp(25),y,left-h.dp(10),y,line);
            c.drawLine(left+width+h.dp(10),y,left+width+h.dp(25),y,line);
        }
        c.restore();
    }
}
