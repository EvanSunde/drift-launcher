package dev.drift.home;

import android.graphics.*;
import android.view.*;
import android.widget.*;

/** One clock design per photo. Auto splits around a central subject. */
final class ClockDesign {
    static final String[] shapes={"Auto","Wide","Stack","Split"};
    static final String[] faces={"Light","Bold","Serif","Mono","Outline"};
    static final String[] tones={"Auto","White","Ink","Tint","Fade"};
    final Home h;
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
    int shape,face,tone,size=100,align,preview;
    float maskCoverage;
    Bitmap measuredMask;
    String measuredTime;
    int measuredTop,measuredWidth,measuredHeight,measuredShape,measuredFace,measuredSize,measuredAlign;
    boolean measureOverlap;
    final android.animation.ArgbEvaluator mix=new android.animation.ArgbEvaluator();
    static final String[] fonts={"sans-serif-light","sans-serif-black","serif","monospace","sans-serif-medium"};
    ClockDesign(Home h){this.h=h;}
    int get(String key,int fallback){return h.prefs.getInt("design."+h.current+"."+key,fallback);}
    void set(String key,int value){
        h.prefs.edit().putInt("design."+h.current+"."+key,value).apply();
        h.updateChip();h.clock.invalidate();
    }
    void read(Bitmap mask){
        shape=get("shape",0);size=preview>0?preview:get("size",100);face=get("face",h.prefs.getBoolean("bold",false)?1:0);
        tone=get("tone",0);align=get("align",1);
        if(shape==0){
            shape=1;
            if(mask!=null){
                int left=0,center=0,right=0;
                for(int y=12;y<55;y+=2)for(int x=0;x<100;x+=2){
                    if(Color.alpha(mask.getPixel(x*mask.getWidth()/100,y*mask.getHeight()/100))<110)continue;
                    if(x<33)left++;else if(x<67)center++;else right++;
                }
                if(center>40&&center>1.45*Math.max(left,right))shape=3;
                else if(Math.abs(left-right)>88){shape=2;align=left>right?2:0;}
            }else if(h.sky.shown!=null){
                Bitmap b=h.sky.shown.mist;
                int l=0,r=0;
                for(int y=1;y<b.getHeight()/2;y++){
                    l+=Color.green(b.getPixel(1,y));r+=Color.green(b.getPixel(7,y));
                }
                if(Math.abs(l-r)>b.getHeight()*33){shape=2;align=l<r?0:2;}
            }
        }
        if(get("align",-1)>=0)align=get("align",1);
        int screen=h.getResources().getConfiguration().screenHeightDp;
        int cap=Math.min(screen<530?84:screen<660?148:242,
            Math.max(58,screen-290-(h.player.slot.getVisibility()==View.VISIBLE?72:0)-(h.widgets.slot.getVisibility()==View.VISIBLE?h.widgets.slot.getHeight()/h.dp(1):0)));
        int height=h.dp(Math.min(cap,Math.round((shape==2?211:139)*size/100f)));
        if(h.clock.getLayoutParams().height!=height){
            h.clock.getLayoutParams().height=height;h.clock.requestLayout();
        }
    }
    void draw(Canvas c,Ridge.Clock v){
        String time=v.getText().toString();
        int mark=time.indexOf(':');
        if(mark<0)return;
        String hour=time.substring(0,mark),minute=time.substring(mark+1);
        float w=v.getWidth(),height=v.getHeight();
        if(w==0||height==0)return;
        paint.reset();paint.setAntiAlias(true);paint.setSubpixelText(true);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.create(fonts[face],0));
        paint.setLetterSpacing(face==3?-.07f:-.045f);
        float scale=size/100f;
        paint.setTextSize(100);
        float span=Math.max(1,shape==1?paint.measureText(time):Math.max(paint.measureText(hour),paint.measureText(minute)));
        float desired=h.dp(shape==2?118:shape==3?108:134)*scale;
        float textSize=Math.min(desired,Math.min((shape==2?.555f:1.1f)*height,(shape==3?.385f:.956f)*w*100/span));
        paint.setTextSize(textSize);
        float x=shape==3?w/2:align==1?w/2:align==0?span*textSize/200+h.dp(4):w-span*textSize/200-h.dp(4);
        float mid=height*.5f-(paint.ascent()+paint.descent())*.5f;
        int accent=h.sky.shown==null?h.accent:h.sky.shown.accent;
        int ink=0xff17202a;
        boolean lightBackground=false;
        if(h.sky.shown!=null){
            Bitmap b=h.sky.shown.mist;
            int sample=b.getPixel(Math.min(8,Math.max(0,(int)(x*9/w))),Math.min(b.getHeight()-1,Math.max(0,(int)((v.getTop()+height/2)*b.getHeight()/Math.max(1,h.root.getHeight())))));
            lightBackground=Color.luminance(sample)>.72;
        }
        int color=tone==2?ink:tone==1?Color.WHITE:tone==3?accent:lightBackground?ink:Color.WHITE;
        paint.setColor(color);
        if(tone==4||tone==0&&!lightBackground)paint.setShader(new LinearGradient(0,0,0,height,
            Color.WHITE,tone==4?accent:(int)mix.evaluate(.47f,Color.WHITE,accent),Shader.TileMode.CLAMP));
        paint.setShadowLayer(h.dp(6),0,h.dp(2),color==ink?0x32ffffff:0x55000000);
        if(face==4){paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Math.max(1,textSize*.016f));}
        // The mask and clock move together during the drag. Sample once per composition.
        measureOverlap=v.mask!=measuredMask||!time.equals(measuredTime)||v.getTop()!=measuredTop
            ||w!=measuredWidth||height!=measuredHeight||shape!=measuredShape||face!=measuredFace
            ||size!=measuredSize||align!=measuredAlign;
        if(measureOverlap){
            maskCoverage=0;measuredMask=v.mask;measuredTime=time;measuredTop=v.getTop();
            measuredWidth=v.getWidth();measuredHeight=v.getHeight();
            measuredShape=shape;measuredFace=face;measuredAlign=align;measuredSize=size;
        }
        if(shape==1)part(c,v,time,x,mid);
        else if(shape==2){part(c,v,hour,x,mid-textSize*.42f);part(c,v,minute,x,mid+textSize*.42f);}
        else{part(c,v,hour,w*.205f,mid);part(c,v,minute,w*.795f,mid);}
    }
    void part(Canvas c,Ridge.Clock view,String digits,float x,float baseline){
        c.drawText(digits,x,baseline,paint);
        Bitmap mask=view.mask;
        if(mask==null||!measureOverlap)return;
        float width=paint.measureText(digits),offset=x-width/2;
        for(int i=0;i<digits.length();i++){
            float step=paint.measureText(digits,i,i+1);
            if(digits.charAt(i)!=':'){
                int sum=0;
                for(int a=0;a<5;a++)for(int b=0;b<6;b++){
                    int u=(int)((view.getLeft()+offset+(a+.5f)*step/5)*mask.getWidth()/Math.max(1,h.root.getWidth()));
                    int y=(int)((view.getTop()+baseline-(b+.5f)*paint.getTextSize()*.12f)*mask.getHeight()/Math.max(1,h.root.getHeight()));
                    if(u>=0&&u<mask.getWidth()&&y>=0&&y<mask.getHeight())sum+=Color.alpha(mask.getPixel(u,y));
                }
                maskCoverage=Math.max(maskCoverage,sum/(255f*30));
            }
            offset+=step;
        }
    }
    void options(Studio.Sheet s,String key,String[] items,int current){
        LinearLayout row=h.stack(true);
        for(int i=0;i<items.length;i++){
            TextView t=h.label(items[i],13);t.setPadding(0,0,0,0);
            t.setMaxLines(1);t.setAutoSizeTextTypeUniformWithConfiguration(9,14,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            int n=i;
            h.press(t,()->{
                set(key,n);select(row,n);t.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            });
            row.addView(t,new LinearLayout.LayoutParams(0,h.dp(40),1));
        }
        select(row,current);s.body.addView(row,-1,h.dp(46));
    }
    void select(LinearLayout row,int selected){
        for(int i=0;i<row.getChildCount();i++){
            TextView t=(TextView)row.getChildAt(i);t.setBackground(selected==i?h.pill(Glass.alpha(h.accent,58),22):null);
            t.setTextColor(selected==i?h.accent:Color.WHITE);
        }
    }
    void slider(Studio.Sheet s,String name,String key,int initial,int min,int max){
        LinearLayout row=h.stack(true);
        TextView title=h.label(name,13);row.addView(title,h.dp(78),-1);
        SeekBar bar=new SeekBar(h);bar.setMax(max-min);bar.setProgress(initial-min);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int v,boolean user){if(user)set(key,v+min);}
            public void onStartTrackingTouch(SeekBar b){s.body.animate().alpha(.48f).setDuration(100).start();}
            public void onStopTrackingTouch(SeekBar b){s.body.animate().alpha(1).setDuration(130).start();}
        });
        row.addView(bar,new LinearLayout.LayoutParams(0,-1,1));s.body.addView(row,-1,h.dp(44));
    }
    void editor(){
        Studio.Sheet s=h.studio.new Sheet("Clock design");
        s.dialog.getWindow().setDimAmount(0);
        options(s,"shape",shapes,get("shape",0));
        options(s,"face",faces,face);options(s,"tone",tones,tone);
        options(s,"align",new String[]{"Left","Center","Right"},align);
        slider(s,"Size","size",size,45,160);
        slider(s,"Height","shift",get("shift",0),-125,180);
        s.row();
        s.tile("clock","Reset photo",()->{
            android.content.SharedPreferences.Editor edit=h.prefs.edit();
            for(String name:new String[]{"size","shape","tone","face","shift","align"})
                edit.remove("design."+h.current+"."+name);
            edit.remove("offset."+h.current).apply();h.updateChip();
        });
        s.tile("check","Done",()->{});s.show();
    }
}
