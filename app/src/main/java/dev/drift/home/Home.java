package dev.drift.home;

import android.animation.*;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.*;
import java.util.function.Consumer;

public final class Home extends Activity {
    SharedPreferences prefs;
    FrameLayout root;
    LinearLayout base, dock, drawer;
    TextView chip, search;
    TextClock clock,date;
    Backdrop sky;
    Apps apps;
    Studio studio;
    int accent=0xffffbc89,ink=0xff181523;
    float progress;
    ValueAnimator slide;
    int revision;
    boolean active;
    String current;
    List<String> playlist=Library.art;
    final Handler main=new Handler(Looper.getMainLooper());
    final Runnable poll=new Runnable(){
        public void run(){
            if(!active)return;
            change(Library::tick,false);
            main.postDelayed(this,30000);
        }
    };
    int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    LinearLayout stack(boolean horizontal){
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(horizontal?0:1);
        l.setGravity(Gravity.CENTER);
        return l;
    }
    GradientDrawable pill(int color,int radius){
        GradientDrawable d=new GradientDrawable();
        d.setCornerRadius(dp(radius));d.setColor(color);
        d.setStroke(1,0x2dffffff);
        return d;
    }
    TextView label(String s,int size){
        TextView t=new TextView(this);
        t.setText(s);t.setTextSize(size);t.setTextColor(Color.WHITE);
        t.setGravity(Gravity.CENTER);t.setPadding(dp(8),0,dp(8),0);
        return t;
    }
    void press(View v,Runnable action){
        v.setOnClickListener(a->action.run());
        v.setOnTouchListener((a,e)->{
            float scale=e.getActionMasked()==MotionEvent.ACTION_DOWN?.93f:1;
            if(e.getActionMasked()!=MotionEvent.ACTION_MOVE)
                a.animate().scaleX(scale).scaleY(scale).setDuration(scale==1?155:80).start();
            return false;
        });
    }
    void hold(View v,Runnable r){
        v.setOnLongClickListener(a->{r.run();return true;});
    }
    void say(String s){ Toast.makeText(this,s,Toast.LENGTH_SHORT).show(); }
    void open(Intent i){
        try{startActivity(i);}catch(Exception e){say("Unavailable on this device");}
    }
    public void onCreate(Bundle saved){
        super.onCreate(saved);
        prefs=getSharedPreferences("drift",0);
        root=new FrameLayout(this);
        sky=new Backdrop();
        root.addView(sky,-1,-1);
        base=stack(false);
        root.addView(base,-1,-1);
        base.setPadding(dp(19),dp(20),dp(19),dp(16));
        date=new TextClock(this);
        date.setFormat12Hour("EEEE   ·   MMM d");date.setFormat24Hour(date.getFormat12Hour());
        date.setLetterSpacing(.08f);date.setTextSize(15);date.setTextColor(Color.WHITE);
        date.setGravity(Gravity.CENTER);
        base.addView(new Space(this),new LinearLayout.LayoutParams(1,0,.16f));
        base.addView(date,-2,dp(36));
        clock=new TextClock(this);
        clock.setFormat12Hour("h:mm");clock.setFormat24Hour("HH:mm");
        clock.setTextColor(Color.WHITE);clock.setGravity(Gravity.CENTER);
        clock.setTypeface(Typeface.create("sans-serif-light",0));clock.setLetterSpacing(-.055f);
        clock.setIncludeFontPadding(false);clock.setShadowLayer(dp(12),0,dp(3),0x40000000);
        clock.setAutoSizeTextTypeUniformWithConfiguration(32,122,2,android.util.TypedValue.COMPLEX_UNIT_DIP);
        base.addView(clock,-1,dp(getResources().getConfiguration().screenHeightDp<560?70:144));
        press(clock,()->open(new Intent(AlarmClock.ACTION_SHOW_ALARMS)));
        hold(clock,()->studio.appearance());
        base.addView(new Space(this),new LinearLayout.LayoutParams(1,0,.84f));
        chip=label("Wallpapers",13);
        chip.setPadding(dp(18),0,dp(18),0);
        base.addView(chip,-2,dp(48));
        press(chip,()->studio.show());hold(chip,()->move(-1));
        base.addView(new Space(this),1,dp(16));
        dock=stack(true);base.addView(dock,-1,dp(74));
        base.addView(new Space(this),1,dp(10));
        search=label("Search apps",16);
        base.addView(search,-1,dp(54));
        press(search,()->settle(true,true));hold(search,()->studio.show());
        drawer=stack(false);drawer.setVisibility(View.INVISIBLE);
        drawer.setPadding(dp(14),dp(26),dp(14),dp(14));root.addView(drawer,-1,-1);
        apps=new Apps(this);studio=new Studio(this);
        gestures();
        tint(accent,ink);
        root.setOnApplyWindowInsetsListener((v,i)->{
            int top=i.getSystemWindowInsetTop(), bottom=i.getSystemWindowInsetBottom();
            int left=i.getSystemWindowInsetLeft(),right=i.getSystemWindowInsetRight();
            base.setPadding(dp(19)+left,dp(20)+top,dp(19)+right,dp(16)+bottom);
            drawer.setPadding(dp(14)+left,dp(8)+top,dp(14)+right,dp(14)+bottom);
            return i.consumeSystemWindowInsets();
        });
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        setContentView(root);
        if(!prefs.getBoolean("intro",false)) root.post(()->{
            prefs.edit().putBoolean("intro",true).apply();
            studio.welcome();
        });
    }
    void gestures(){
        GestureDetector detector=new GestureDetector(this,new GestureDetector.SimpleOnGestureListener(){
            public boolean onDown(MotionEvent e){if(slide!=null)slide.cancel();return true;}
            public boolean onDoubleTap(MotionEvent e){move(1);return true;}
            public void onLongPress(MotionEvent e){if(progress==0){sky.performHapticFeedback(0);studio.show();}}
            public boolean onScroll(MotionEvent a,MotionEvent b,float x,float y){
                if(a!=null)position((a.getY()-b.getY())/(root.getHeight()*.54f));
                return true;
            }
            public boolean onFling(MotionEvent a,MotionEvent b,float x,float y){
                if(y < -dp(650)){settle(true,false);return true;}return false;
            }
        });
        sky.setOnTouchListener((v,e)->{
            detector.onTouchEvent(e);
            int action=e.getActionMasked();
            if((action==1||action==3)&&progress>0&&(slide==null||!slide.isRunning()))
                settle(action==1&&progress>.38f,false);
            return true;
        });
    }
    void position(float f){
        progress=Math.max(0,Math.min(1,f));
        drawer.setVisibility(progress==0?View.INVISIBLE:View.VISIBLE);
        drawer.setTranslationY((1-progress)*drawer.getHeight());
        drawer.setAlpha(Math.min(1,progress*2));
        base.setAlpha(1-progress);
        base.setTranslationY(-dp(50)*progress);
        base.setVisibility(progress==1?View.INVISIBLE:View.VISIBLE);
        sky.invalidate();
    }
    void settle(boolean show,boolean focus){
        if(slide!=null)slide.cancel();
        if(show)drawer.setVisibility(View.VISIBLE);
        if(!show){
            getSystemService(InputMethodManager.class).hideSoftInputFromWindow(root.getWindowToken(),0);
            apps.query.clearFocus();apps.query.setText("");
        }
        slide=ValueAnimator.ofFloat(progress,show?1:0);
        slide.setDuration(245);
        slide.addUpdateListener(v->position((Float)v.getAnimatedValue()));
        slide.start();
        if(focus){
            apps.query.requestFocus();
            apps.query.postDelayed(()->{if(progress>0)getSystemService(InputMethodManager.class).showSoftInput(apps.query,0);},260);
        }
    }
    public void onBackPressed(){ if(progress>0)settle(false,false); }
    public void onNewIntent(Intent i){super.onNewIntent(i);settle(false,false);}
    public void onResume(){
        super.onResume();active=true;apps.refresh();main.post(poll);
    }
    public void onPause(){active=false;main.removeCallbacks(poll);super.onPause();}
    void move(int dir){
        sky.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        change(l->l.step(dir,null),true);
    }
    void change(Consumer<Library> mutation,boolean report){
        int version=++revision;
        int w=getResources().getDisplayMetrics().widthPixels,h=getResources().getDisplayMetrics().heightPixels;
        String before=current;
        Library.io.execute(()->{
            Library lib=new Library(this);
            mutation.accept(lib);
            lib.step(0,null);
            Scene scene=lib.current.equals(before)?null:new Scene(this,lib.current,w,h);
            main.post(()->{
                if(isDestroyed())return;
                if(report&&lib.error!=null)say(lib.error);
                if(version!=revision)return;
                current=lib.current;playlist=lib.list;
                if(scene!=null)sky.replace(scene);
                if(report&&scene==null&&lib.error==null&&playlist.size()==1)say("Add another photo to rotate wallpapers");
                if(scene!=null&&scene.failed)say("Picture unavailable. Showing Ember. Remove or reselect this image.");
                updateChip();
            });
        });
    }
    void updateChip(){
        String name=Library.art.contains(current)?current:"Playlist";
        chip.setText(name+"    ·    "+(playlist.indexOf(current)+1)+" / "+playlist.size()+"     ›");
        clock.setVisibility(prefs.getBoolean("clock",true)?View.VISIBLE:View.INVISIBLE);
        date.setVisibility(clock.getVisibility());
        clock.setTypeface(Typeface.create(prefs.getBoolean("bold",false)?"sans-serif-black":"sans-serif-light",0));
    }
    void tint(int color,int dark){
        accent=color;ink=dark;
        chip.setTextColor(accent);chip.setBackground(pill((ink&0xffffff)|0xab000000,28));
        dock.setBackground(pill((ink&0xffffff)|0x99000000,30));
        search.setBackground(pill(accent,28));search.setTextColor(ink);
        apps.query.setBackground(pill(accent,30));apps.query.setTextColor(ink);
        apps.query.setHintTextColor((ink&0xffffff)|0xb0000000);
    }
    public void onActivityResult(int req,int result,Intent data){
        super.onActivityResult(req,result,data);
        if(result==RESULT_OK && data!=null) studio.receive(req,data);
    }
    final class Backdrop extends View {
        Scene shown,old;
        ValueAnimator fade;
        float blend;
        Backdrop(){super(Home.this);}
        void replace(Scene next){
            if(fade!=null)fade.cancel();
            old=shown;shown=next;
            int a=accent,b=ink;
            fade=ValueAnimator.ofFloat(0,1);fade.setDuration(old==null?0:520);
            ArgbEvaluator mix=new ArgbEvaluator();
            fade.addUpdateListener(v->{
                blend=(Float)v.getAnimatedValue();
                if(blend>=1)old=null;
                tint((int)mix.evaluate(blend,a,next.accent),(int)mix.evaluate(blend,b,next.ink));
                invalidate();
            });
            fade.start();
        }
        protected void onDraw(Canvas c){
            if(shown==null)return;
            float scale=1+.065f*progress;
            c.save(); c.scale(scale,scale,getWidth()/2f,getHeight()/2f);
            if(old!=null)Scene.cover(c,old.image,255);
            Scene.cover(c,shown.image,old==null?255:(int)(255*blend));
            float haze=Math.max(Math.max(progress,prefs.getInt("soft",0)/100f),old==null?0:.65f*(float)Math.sin(Math.PI*blend));
            if(haze>0)Scene.cover(c,shown.mist,(int)(haze*255));
            c.restore();
            Paint p=new Paint();
            p.setShader(new LinearGradient(0,0,0,getHeight(),new int[]{0x65071123,0x49071123,0,0x9505101d},
                new float[]{0,.28f,.53f,1},Shader.TileMode.CLAMP));
            c.drawPaint(p);
            c.drawColor((ink&0xffffff)|((int)(progress*220)<<24));
        }
    }
}
