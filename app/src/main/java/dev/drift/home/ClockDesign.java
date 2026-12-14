package dev.drift.home;

import android.graphics.*;
import android.view.*;
import android.widget.*;

/** One clock design per photo. Auto splits around a central subject. */
final class ClockDesign {
    static final String[] shapes={"Auto","Wide","Stack","Split"};
    static final String[] faces={"Fluid","Bold","Serif","Mono","Outline"};
    static final String[] tones={"Auto","White","Ink","Tint","Fade","Hue"};
    final Home h;
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
    int shape,face,tone,size=100,align,preview;
    float maskCoverage;
    Scene analyzed;
    Bitmap sampled;
    Composition.Fit fit=new Composition.Fit();
    boolean adaptive;
    int presence=1,previousPresence=-1;
    float volume(){return presence==0?.67f:presence==2?1.29f:1;}
    static final String[] moods={"Subtle","Balanced","Expressive"};
    Typeface adaptiveFont;
    final Typeface baseFont=Typeface.create("sans-serif",0);
    int weight;
    float tracking;
    Bitmap measuredMask;
    String measuredTime;
    int measuredTop,measuredWidth,measuredHeight,measuredShape,measuredFace,measuredSize,measuredAlign;
    boolean measureOverlap;
    final android.animation.ArgbEvaluator mix=new android.animation.ArgbEvaluator();
    static final String[] fonts={"sans-serif-light","sans-serif-black","serif","monospace","sans-serif-medium"};
    ClockDesign(Home h){this.h=h;}
    int get(String key,int fallback){return h.prefs.getInt("design."+h.current+"."+key,fallback);}
    void set(String key,int value){
        measuredTime=null;
        h.prefs.edit().putInt("design."+h.current+"."+key,value).apply();
        h.placeTime();h.clock.invalidate();
    }
    void read(Bitmap mask){
        shape=get("shape",0);size=preview>0?preview:get("size",100);face=get("face",h.prefs.getBoolean("bold",false)?1:0);
        tone=get("tone",0);align=get("align",1);
        presence=h.prefs.getInt("clockPresence",1);
        adaptive=shape==0;
        if(analyzed!=h.sky.shown||sampled!=mask||previousPresence!=presence){
            previousPresence=presence;analyzed=h.sky.shown;sampled=mask;
            fit=analyzed==null?new Composition.Fit():analyzed.composition.fit(mask);
            if(analyzed!=null&&presence==2)fit=analyzed.composition.expressive(mask,fit);
            measuredTime=null;
        }
        if(adaptive){
            shape=presence==0?1:fit.shape;
            if(get("align",-1)<0)align=fit.x<.36f?0:fit.x>.64f?2:1;
        }
        weight=get("weight",Math.round((presence==0?280:presence==2?630:390)+Math.min(1,fit.energy*2.1f)*210));
        tracking=get("tracking",Math.round((presence==0?-22:presence==2?-63:-50)+fit.energy*30))/1000f;
        if(adaptiveFont==null||adaptiveFont.getWeight()!=weight)
            adaptiveFont=Typeface.create(baseFont,weight,false);
        int dateInk=fit.luma>.65f?h.ink:Color.WHITE;
        ((DateLine)h.date).compose(presence,shape==3?1:align,dateInk);
        int screen=h.getResources().getConfiguration().screenHeightDp;
        int cap=Math.min(screen<530?84:screen<660?148:presence==2?310:242,
            Math.max(58,screen-290-(h.deck.rail.getVisibility()==View.VISIBLE?56:0)-(h.deck.counter.getVisibility()==View.VISIBLE?38:0)-(h.deck.extra.getVisibility()==View.VISIBLE||h.player.slot.getVisibility()==View.VISIBLE?72:0)-(h.widgets.slot.getVisibility()==View.VISIBLE?h.widgets.slot.getHeight()/h.dp(1):0)));
        int height=h.dp(Math.min(cap,Math.round((shape==2?211:shape==3?125:139)*size/100f*volume())));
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
        paint.setTypeface(face==0?adaptiveFont:Typeface.create(fonts[face],0));
        paint.setLetterSpacing(face==3?-.07f:tracking);
        float scale=size/100f*volume();
        if(presence==2)paint.setTextScaleX(.84f);
        paint.setTextSize(100);
        float span=Math.max(1,shape==1?paint.measureText(time):Math.max(paint.measureText(hour),paint.measureText(minute)));
        float desired=h.dp(shape==2?118:shape==3?108:134)*scale;
        float available=shape==3?(adaptive?fit.splitWidth:.385f):.956f;
        if(adaptive&&shape!=3&&presence!=0)available=Math.min(.956f,fit.width*(shape==2?1.06f:1.015f)*Math.max(1,scale));
        float textSize=Math.min(desired,Math.min((shape==2?.555f:1.1f)*height,available*w*100/span));
        paint.setTextSize(textSize);
        float x=shape==3?w/2:align==1?w/2:align==0?span*textSize/200+h.dp(4):w-span*textSize/200-h.dp(4);
        if(adaptive&&shape!=3&&get("align",-1)<0){
            float half=span*textSize/200;
            x=Composition.clamp(fit.x*w,half,w-half);
        }
        float mid=height*.5f-(paint.ascent()+paint.descent())*.5f;
        int accent=adaptive?Glass.mix(h.accent,Glass.mix(fit.local,Color.WHITE,.45f),.35f):h.accent;
        int ink=0xff17202a;
        boolean lightBackground=false;
        if(h.sky.shown!=null){
            Bitmap b=h.sky.shown.mist;
            int sample=b.getPixel(Math.min(8,Math.max(0,(int)(x*9/w))),Math.min(b.getHeight()-1,Math.max(0,(int)((v.getTop()+height/2)*b.getHeight()/Math.max(1,h.root.getHeight())))));
            lightBackground=adaptive?fit.luma>.65f:Color.luminance(sample)>.72;
        }
        int color=tone==2?ink:tone==1?Color.WHITE:tone==3?accent:lightBackground?ink:Color.WHITE;
        if(tone==5)color=Color.HSVToColor(new float[]{get("hue",205),.56f,1});
        paint.setColor(color);
        if(tone==4||tone==0&&!lightBackground)paint.setShader(new LinearGradient(0,0,0,height,
            Color.WHITE,tone==4?accent:(int)mix.evaluate(.47f,Color.WHITE,accent),Shader.TileMode.CLAMP));
        if(presence==2&&tone==0&&!lightBackground&&h.sky.shown!=null){
            int alt=h.sky.shown.composition.secondary;
            paint.setShader(new LinearGradient(0,0,w,height,new int[]{Glass.mix(alt,Color.WHITE,.54f),
                0xfffefaff,Glass.mix(h.accent,Color.WHITE,.16f)},null,Shader.TileMode.CLAMP));
        }
        paint.setShadowLayer(h.dp(5+Math.round(fit.energy*9)),0,h.dp(2),color==ink?0x55ffffff:0x77000000);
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
        else{
            float tilt=adaptive?fit.tilt*height:0;
            part(c,v,hour,w*(adaptive?fit.left:.205f),mid+tilt);
            part(c,v,minute,w*(adaptive?fit.right:.795f),mid-tilt);
        }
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
                if(key.equals("presence")){
                    h.prefs.edit().putInt("clockPresence",n).apply();h.placeTime();
                }else set(key,n);
                select(row,n);t.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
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
            public void onProgressChanged(SeekBar b,int v,boolean user){if(user){
                    if(key.equals("weight")||key.equals("hue")){
                        boolean font=key.equals("weight");
                        h.prefs.edit().putInt("design."+h.current+"."+(font?"face":"tone"),font?0:5).apply();
                        select((LinearLayout)s.body.getChildAt(2),font?0:5);
                    }
                    set(key,v+min);
                }}
            public void onStartTrackingTouch(SeekBar b){s.body.animate().alpha(.48f).setDuration(100).start();}
            public void onStopTrackingTouch(SeekBar b){s.body.animate().alpha(1).setDuration(130).start();}
        });
        row.addView(bar,new LinearLayout.LayoutParams(0,-1,1));s.body.addView(row,-1,h.dp(44));
    }
    void editor(){editor(0);}
    void editor(int section){
        Studio.Sheet s=h.studio.new Sheet("Clock design");
        s.dialog.getWindow().setDimAmount(0);
        s.row();
        for(int i=0;i<3;i++){
            int tab=i;
            s.tile(new String[]{"stack","settings","colors"}[i],new String[]{"Layout","Type","Color"}[i],()->editor(tab));
            View v=s.actions.getChildAt(i);
            v.setBackground(h.pill(i==section?Glass.alpha(h.accent,64):0x0cffffff,18));
            v.setSelected(i==section);
        }
        if(section==0){
            options(s,"presence",moods,presence);
            options(s,"shape",shapes,get("shape",0));
            options(s,"align",new String[]{"Left","Center","Right"},align);
            slider(s,"Size","size",size,45,160);
            slider(s,"Height","shift",get("shift",0),-125,180);
        }else if(section==1){
            options(s,"face",faces,face);
            slider(s,"Weight","weight",weight,180,850);
            slider(s,"Spacing","tracking",Math.round(tracking*1000),-90,90);
        }else{
            options(s,"tone",tones,tone);
            slider(s,"Hue","hue",get("hue",205),0,359);
        }
        s.row();
        s.tile("cycle","Reset photo",()->{
            android.content.SharedPreferences.Editor edit=h.prefs.edit();
            for(String name:new String[]{"size","shape","tone","face","shift","align","weight","tracking","hue"})
                edit.remove("design."+h.current+"."+name);
            edit.remove("offset."+h.current).apply();h.updateChip();
        });
        s.tile("check","Done",()->{});s.show();
    }
}
