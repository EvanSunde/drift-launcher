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
    LinearLayout bottom;
    Modes modes;
    int displayedMode=-1;
    TextClock clock,date;
    Space beforeTime,afterTime;
    boolean depth;
    final DepthEngine engine=new DepthEngine(this);
    final DepthPlane plane=new DepthPlane(this);
    final ClockDesign design=new ClockDesign(this);
    Backdrop sky;
    Apps apps;
    Widgets widgets;
    WidgetShelf shelf;
    Playback.Player player;
    ContextDeck deck;
    final Agenda agenda=new Agenda(this);
    final Folders folders=new Folders(this);
    final Assist assist=new Assist(this);
    Studio studio;
    final HomeSearch finder=new HomeSearch(this);
    int accent=0xffffbc89,ink=0xff181523;
    float progress;
    ValueAnimator slide;
    int revision;
    boolean active;
    String current;
    List<String> playlist=Library.art;
    final Handler main=new Handler(Looper.getMainLooper());
    long checkedApps=-60000;
    boolean started;
    final Runnable checkInventory=()->{
        if(!active)return;
        apps.refresh();checkedApps=SystemClock.elapsedRealtime();
    };
    final Runnable resumeServices=()->{
        if(!active)return;
        if(!started){widgets.start();started=true;}
        player.connect();deck.start();
        long now=SystemClock.elapsedRealtime();
        main.removeCallbacks(checkInventory);
        main.postDelayed(checkInventory,Math.max(0,15000-(now-checkedApps)));
        main.removeCallbacks(this.poll);this.poll.run();
    };
    final Runnable poll=new Runnable(){
        public void run(){
            if(!active)return;
            agenda.poll();change(Library::tick,false);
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
            if(prefs.getBoolean("calm",false))return false;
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
        root=new MotionRoot(this);
        sky=new Backdrop();
        root.addView(sky,-1,-1);
        Scene retained=Wall.latest;
        if(retained!=null&&retained.id.equals(prefs.getString("current","Ember")))sky.underlay=retained;
        base=stack(false);
        root.addView(base,-1,-1);
        base.setPadding(dp(19),dp(20),dp(19),dp(16));
        date=new DateLine(this);
        date.setFormat12Hour("EEEE   ·   MMM d");date.setFormat24Hour(date.getFormat12Hour());
        date.setLetterSpacing(.08f);date.setTextSize(15);date.setTextColor(Color.WHITE);
        date.setGravity(Gravity.CENTER);
        beforeTime=new Space(this);afterTime=new Space(this);
        base.addView(beforeTime,new LinearLayout.LayoutParams(1,0,.16f));
        base.addView(date,-1,dp(36));
        clock=new Ridge.Clock(this);
        clock.setFormat12Hour("h:mm");clock.setFormat24Hour("HH:mm");
        clock.setTextColor(Color.WHITE);clock.setGravity(Gravity.CENTER);
        clock.setTypeface(Typeface.create("sans-serif-light",0));clock.setLetterSpacing(-.055f);
        clock.setIncludeFontPadding(false);clock.setShadowLayer(dp(12),0,dp(3),0x40000000);
        clock.setAutoSizeTextTypeUniformWithConfiguration(32,122,2,android.util.TypedValue.COMPLEX_UNIT_DIP);
        int height=getResources().getConfiguration().screenHeightDp;
        base.addView(clock,-1,dp(height<460?62:height<660?110:142));
        press(clock,()->open(new Intent(AlarmClock.ACTION_SHOW_ALARMS)));
        hold(clock,()->design.editor());
        base.addView(afterTime,new LinearLayout.LayoutParams(1,0,.84f));
        modes=new Modes(this);
        widgets=new Widgets(this);
        player=new Playback.Player(this);
        deck=new ContextDeck(this);
        dock=stack(true);base.addView(dock,-1,dp(70));
        base.addView(new Space(this),1,dp(8));
        bottom=stack(true);
        bottom.setPadding(dp(5),0,dp(5),0);
        base.addView(bottom,-1,dp(58));
        chip=label("Everyday",13);
        chip.setMaxLines(1);chip.setAutoSizeTextTypeUniformWithConfiguration(10,13,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        bottom.addView(chip,dp(92),dp(48));
        press(chip,()->modes.show());hold(chip,()->move(-1));
        LinearLayout find=stack(true);
        find.addView(new Glyph(this,"search",Color.WHITE),dp(18),dp(18));
        search=label("Search",15);
        find.addView(search,-2,-2);
        bottom.addView(find,new LinearLayout.LayoutParams(0,-1,1));
        press(find,finder::show);hold(find,()->studio.scratchpad());
        FrameLayout edit=new FrameLayout(this);edit.setContentDescription("Home studio");
        edit.addView(new Glyph(this,"settings",Color.WHITE),new FrameLayout.LayoutParams(dp(22),dp(22),Gravity.CENTER));
        bottom.addView(edit,dp(48),dp(48));press(edit,()->studio.show());
        drawer=stack(false);drawer.setClickable(true);drawer.setVisibility(View.INVISIBLE);
        drawer.setPadding(dp(14),dp(26),dp(14),dp(14));root.addView(drawer,-1,-1);
        apps=new Apps(this);studio=new Studio(this);
        shelf=new WidgetShelf(this);
        gestures();
        IntentFilter events=new IntentFilter(Intent.ACTION_SCREEN_OFF);
        events.addAction(Intent.ACTION_USER_PRESENT);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(screen,events,Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(screen,events);
        tint(accent,ink);
        root.setOnApplyWindowInsetsListener((v,i)->{
            int top=i.getSystemWindowInsetTop(), bottom=i.getSystemWindowInsetBottom();
            int left=i.getSystemWindowInsetLeft(),right=i.getSystemWindowInsetRight();
            int side=dp(getResources().getConfiguration().screenWidthDp<360?12:18);
            base.setPadding(side+left,dp(10)+top,side+right,dp(12)+Math.min(bottom,i.getStableInsetBottom()));
            shelf.setPadding(side+left,dp(14)+top,side+right,dp(14)+Math.min(bottom,i.getStableInsetBottom()));
            drawer.setPadding(dp(14)+left,dp(8)+top,dp(14)+right,dp(14)+bottom);
            return i.consumeSystemWindowInsets();
        });
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        setContentView(root);
        base.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->placeTime());
        clock.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            if(ob<=ot||t==ot||progress!=0||prefs.getBoolean("calm",false)||design.preview>0)return;
            float delta=ot-t+v.getTranslationY();
            v.animate().cancel();date.animate().cancel();
            v.setTranslationY(delta);date.setTranslationY(delta);
            v.animate().translationY(0).setDuration(330).start();
            date.animate().translationY(0).setDuration(330).start();
        });
        if(!prefs.getBoolean("intro",false)) root.post(()->{
            prefs.edit().putBoolean("intro",true).apply();
            studio.welcome();
        });
    }
    boolean waitingForUnlock;
    ValueAnimator welcome;
    float wake;
    final BroadcastReceiver screen=new BroadcastReceiver(){
        public void onReceive(Context context,Intent intent){
            if(Intent.ACTION_SCREEN_OFF.equals(intent.getAction())){
                waitingForUnlock=true;
                if(welcome!=null)welcome.cancel();
                wake=0;sky.invalidate();
            }else if(Intent.ACTION_USER_PRESENT.equals(intent.getAction())){
                if(active){deck.signals.start();unlock();}
                else if(!hasWindowFocus())main.postDelayed(()->{if(!active)waitingForUnlock=false;},1000);
            }
        }
    };
    @Override protected void onDestroy(){
        unregisterReceiver(screen);
        if(welcome!=null)welcome.cancel();
        if(Playback.visible.get()==this)Playback.visible.clear();
        super.onDestroy();
    }
    @Override public void onWindowFocusChanged(boolean focus){
        super.onWindowFocusChanged(focus);
        if(focus)unlock();
    }
    void unlock(){
        if(!waitingForUnlock||!active||!hasWindowFocus()||getSystemService(KeyguardManager.class).isKeyguardLocked()
            ||!getSystemService(PowerManager.class).isInteractive())return;
        waitingForUnlock=false;
        if(progress>0||shelf.progress>0||prefs.getBoolean("calm",false))return;
        welcome=ValueAnimator.ofFloat(1,0);welcome.setDuration(610);
        welcome.setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f));
        welcome.addUpdateListener(a->{wake=(float)a.getAnimatedValue();sky.invalidate();clock.invalidate();});
        welcome.start();
    }
    void gestures(){
        GestureDetector detector=new GestureDetector(this,new GestureDetector.SimpleOnGestureListener(){
            public boolean onDown(MotionEvent e){return true;}
            public boolean onDoubleTap(MotionEvent e){
                int tap=prefs.getInt("tap",0);
                if(tap==1)finder.show();else if(tap==2)studio.scratchpad();else move(1);
                return true;
            }
            public void onLongPress(MotionEvent e){if(progress==0){sky.performHapticFeedback(0);studio.show();}}
        });
        sky.setOnTouchListener((v,e)->detector.onTouchEvent(e));
    }
    void position(float f){
        progress=Math.max(0,Math.min(1,f));
        float p=progress, rest=1-p;
        drawer.setVisibility(p==0?View.INVISIBLE:View.VISIBLE);
        drawer.setTranslationY(rest*root.getHeight());
        drawer.setAlpha(Math.min(1,p*3));
        apps.panel.setScaleX(1-.085f*rest);
        apps.panel.setScaleY(1-.085f*rest);
        apps.panel.setTranslationY(dp(46)*rest);
        apps.navigation.setTranslationY(dp(26)*rest);
        base.setAlpha(1-Math.min(1,p*1.35f));
        base.setScaleX(1-.11f*p);base.setScaleY(1-.11f*p);
        base.setTranslationY(-dp(66)*p);
        dock.setTranslationY(-dp(42)*p);
        dock.setAlpha(Math.max(0,1-p*2.8f));bottom.setAlpha(Math.max(0,1-p*3.2f));
        if(p>0&&clock.getTranslationY()!=-dp(20)*p){clock.animate().cancel();date.animate().cancel();date.setTranslationY(0);}
        clock.setTranslationY(-dp(20)*p);
        if(depth)clock.invalidate();
        base.setVisibility(p==1?View.INVISIBLE:View.VISIBLE);
        sky.invalidate();root.invalidate();
    }
    void settle(boolean show,boolean focus){
        ((MotionRoot)root).focusX=root.getWidth()/2f;
        release(show,focus,0);
    }
    void release(boolean show,boolean focus,float velocity){
        if(slide!=null)slide.cancel();
        base.animate().cancel();
        if(!show&&apps.bar.getVisibility()==View.VISIBLE){
            getSystemService(InputMethodManager.class).hideSoftInputFromWindow(root.getWindowToken(),0);
            apps.query.clearFocus();
        }
        float from=progress,end=show?1:0;
        float speed=Math.max(-7,Math.min(7,velocity));
        slide=ValueAnimator.ofFloat(0,1);
        slide.setInterpolator(new android.view.animation.LinearInterpolator());
        slide.setDuration(from==end||prefs.getBoolean("calm",false)?0:435);
        slide.addUpdateListener(v->{
            float t=(Float)v.getAnimatedValue();
            position(t>=1?end:MotionRoot.spring(from,end,speed,t*.435f));
            if(t>=1&&!show){
                if(apps.bar.getVisibility()==View.VISIBLE)apps.endSearch();
                if(apps.tab!=0){apps.switchTab(0,-1);apps.updateIndicator(false);}
            }
        });
        slide.start();
        if(focus){
            apps.query.postDelayed(()->{if(progress>.85f&&active)apps.startSearch();},185);
        }
    }
    public void onBackPressed(){ if(shelf.progress>0)shelf.release(false,0);else if(progress>0&&!apps.back())settle(false,false); }
    public void onNewIntent(Intent i){
        super.onNewIntent(i);finder.dismiss();if(shelf.progress>0)shelf.release(false,0);
        if(progress>0)settle(false,false);
    }
    public void onStop(){
        apps.resetAfterLaunch();
        if(started){widgets.stop();started=false;}
        super.onStop();
    }
    public void onResume(){
        super.onResume();active=true;
        if(getSystemService(KeyguardManager.class).isKeyguardLocked())waitingForUnlock=true;
        root.post(this::unlock);
        Playback.visible=new java.lang.ref.WeakReference<>(this);
        if(sky.shown==null){
            // Never make the first wallpaper wait on scanning a folder or querying app metadata.
            change(l->{},false);
            apps.refresh();checkedApps=SystemClock.elapsedRealtime();
        }
        root.postOnAnimation(()->{if(active){main.removeCallbacks(resumeServices);main.postDelayed(resumeServices,65);}});
    }
    public void onPause(){
        active=false;main.removeCallbacks(checkInventory);main.removeCallbacks(resumeServices);main.removeCallbacks(poll);
        agenda.reset();deck.stop();player.disconnect();super.onPause();
    }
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
            Scene cached=Wall.latest;
            boolean reuse=cached!=null&&!cached.failed&&cached.id.equals(lib.current)
                &&Math.abs(cached.image.getWidth()/(float)cached.image.getHeight()-w/(float)h)<.015f;
            Scene scene=lib.current.equals(before)?null:reuse?cached:new Scene(this,lib.current,w,h);
            main.post(()->{
                if(isDestroyed())return;
                if(report&&lib.error!=null)say(lib.error);
                if(version!=revision)return;
                current=lib.current;playlist=lib.list;
                if(scene!=null)sky.replace(scene);

                if(scene!=null&&scene.failed)say("Picture unavailable. Showing Ember. Remove or reselect this image.");
                updateChip();
                engine.detect(sky.shown,false);
            });
        });
    }
    void placeTime(){
        if(sky.shown==null || current==null)return;
        depth=prefs.getBoolean("depth."+current,!Library.art.contains(current)&&prefs.getBoolean("ml",true));
        Ridge.Clock digits=(Ridge.Clock)clock;
        digits.load(current);
        plane.bind(sky.shown,depth?digits.mask:null);
        design.read(depth?digits.mask:null);
        int room=beforeTime.getHeight()+afterTime.getHeight();
        if(room<=0)return;
        float ratio=.16f;
        if(design.adaptive&&(digits.mask!=null||!depth||!prefs.getBoolean("depth."+current,false))){
            float target=(design.presence==0?.17f:design.fit.y)*root.getHeight()-clock.getLayoutParams().height*.5f;
            int offset=dp(prefs.getInt("offset."+current,50)-50);
            ratio=(target+offset-base.getPaddingTop()-date.getHeight())/room;
        }else if(depth&&(digits.mask!=null||prefs.getBoolean("depth."+current,false))){
            float target=(digits.mask==null?sky.shown.ridge.level:digits.heightFraction)*root.getHeight()-clock.getHeight()*.84f;
            int offset=dp(prefs.getInt("offset."+current,50)-50);
            ratio=Math.max(0,Math.min(1,(target+offset-base.getPaddingTop()-date.getHeight())/room));
        }
        ratio=Math.max(0,Math.min(1,ratio+dp(design.get("shift",0))/(float)room));
        LinearLayout.LayoutParams top=(LinearLayout.LayoutParams)beforeTime.getLayoutParams();
        LinearLayout.LayoutParams bottom=(LinearLayout.LayoutParams)afterTime.getLayoutParams();
        if(Math.abs(top.weight-ratio)>.001f){
            top.weight=ratio;bottom.weight=1-ratio;
            beforeTime.setLayoutParams(top);afterTime.setLayoutParams(bottom);
        }
        clock.invalidate();
    }
    void updateChip(){
        int mode=prefs.getInt("mode",0);
        chip.setText(Modes.names[mode]);
        if(displayedMode!=mode){
            if(displayedMode>=0){
                apps.density();apps.dock();apps.filter();
                if(progress==0&&!prefs.getBoolean("calm",false)){base.setAlpha(.6f);base.animate().alpha(1).setDuration(210).start();}
                sky.invalidate();
            }
            displayedMode=mode;
        }
        deck.refresh();
        clock.setVisibility(prefs.getBoolean("clock",true)?View.VISIBLE:View.GONE);
        date.setVisibility(clock.getVisibility());
        clock.setTypeface(Typeface.create(prefs.getBoolean("bold",false)?"sans-serif-black":"sans-serif-light",0));
        placeTime();
    }
    void tint(int color,int dark){
        int fixed=prefs.getInt("fixedAccent",0);accent=fixed==0?color:fixed;ink=dark;
        chip.setTextColor(Color.WHITE);
        glass(chip,25,true);glass(bottom,30,false);glass(apps.navigation,30,false);
        apps.query.setTextColor(Color.WHITE);apps.query.setHintTextColor(0xc9ffffff);
        apps.count.setTextColor(accent);
        clock.invalidate();
    }
    void glass(View v,int radius,boolean light){
        if(v.getBackground() instanceof Glass)((Glass)v.getBackground()).tint(accent);
        else v.setBackground(new Glass(this,accent,radius,light));
    }
    public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
        super.onRequestPermissionsResult(request,permissions,results);
        if(request==Agenda.REQUEST){
            agenda.set(agenda.allowed());
            if(!agenda.allowed())say("Calendar card remains off");
        }
    }
    public void onActivityResult(int req,int result,Intent data){
        super.onActivityResult(req,result,data);
        if(req==Widgets.PICK||req==Widgets.CONFIG){widgets.result(req,result);return;}
        if(result==RESULT_OK && data!=null) studio.receive(req,data);
    }
    final class Backdrop extends View {
        Scene shown,old,underlay;
        ValueAnimator fade;
        float blend;
        Bitmap outgoing;
        Backdrop(){super(Home.this);}
        void replace(Scene next){
            if(fade!=null)fade.cancel();
            outgoing=plane.plate;
            old=shown;shown=next;underlay=null;
            if(!next.failed){Wall.latest=next;prefs.edit().putInt("wallShade",Glass.mix(next.ink,next.accent,.23f)).apply();}
            int a=accent,b=ink;
            fade=ValueAnimator.ofFloat(0,1);fade.setDuration(old==null||prefs.getBoolean("calm",false)?0:660);
            ArgbEvaluator mix=new ArgbEvaluator();
            fade.addUpdateListener(v->{
                blend=(Float)v.getAnimatedValue();
                if(blend>=1){old=null;outgoing=null;}
                tint((int)mix.evaluate(blend,a,next.accent),(int)mix.evaluate(blend,b,next.ink));
                if(blend>=1){apps.filter();apps.updateIndicator(false);apps.recolor();deck.refresh();}
                invalidate();
            });
            fade.start();
        }
        final Paint shade=new Paint(),ambience=new Paint();
        protected void onSizeChanged(int w,int height,int ow,int oh){
            super.onSizeChanged(w,height,ow,oh);
            if(height>0)ambience.setShader(new LinearGradient(0,height*.48f,0,height,
                new int[]{0,0x10070914,0x85070914,0x19070914},new float[]{0,.26f,.68f,1},Shader.TileMode.CLAMP));
            if(height>0)shade.setShader(new LinearGradient(0,0,0,height,new int[]{0x65071123,0x49071123,0,0x9505101d},
                new float[]{0,.28f,.53f,1},Shader.TileMode.CLAMP));
        }
        protected void onDraw(Canvas c){
            if(shown==null){if(underlay!=null)Scene.cover(c,underlay.image,255);return;}
            float side=shelf==null?0:shelf.progress;
            float entrance=Math.max(wake,old==null?0:1-blend);
            float scale=prefs.getBoolean("calm",false)?1:1+.083f*progress+.058f*entrance+.046f*side;
            c.save(); c.scale(scale,scale,getWidth()/2f,getHeight()/2f);
            if(old!=null){
                Scene.cover(c,old.image,255);
                Scene.cover(c,old.mist,(int)(135*blend));
            }
            Scene.cover(c,shown.image,old==null?255:(int)(255*blend));
            float haze=Math.max(Math.max(progress,prefs.getInt("soft",0)/100f),old==null?0:.65f*(float)Math.sin(Math.PI*blend));
            haze=Math.max(haze,Math.max(.48f*wake,.84f*side));
            if(haze>0)Scene.cover(c,shown.mist,(int)(haze*255));
            c.restore();
            if(outgoing!=null&&old!=null){
                c.save();c.scale(1+.072f*blend,1+.072f*blend,getWidth()/2f,getHeight()*.53f);
                Scene.cover(c,outgoing,(int)(255*(1-blend)*(1-blend)));c.restore();
            }
            plane.draw(c,Math.max(progress,side*.64f),prefs.getInt("soft",0)/100f,blend);
            c.drawPaint(shade);
            if((deck.rail.getVisibility()==VISIBLE||!deck.pages.isEmpty())&&progress<1){
                ambience.setAlpha((int)(255*(1-progress)));c.drawPaint(ambience);
            }
            c.drawColor((ink&0xffffff)|((int)(progress*48)<<24));
        }
    }
}
