package dev.drift.home;

import android.app.AlarmManager;
import android.content.*;
import android.graphics.*;
import android.media.*;
import android.media.session.PlaybackState;
import android.os.*;
import android.provider.AlarmClock;
import android.view.*;
import android.widget.*;
import java.util.*;

/** One information slot and an independent, optional ribbon of predictions. */
final class ContextDeck {
    final Home h;
    final LinearLayout extra,rail;
    final Signals signals;
    String railKey="";
    final TextView counter;
    final AudioManager audio;
    final List<String> pages=new ArrayList<>();
    boolean headset,registered;
    String page="",fingerprint="";
    long manualUntil;
    final AudioDeviceCallback devices=new AudioDeviceCallback(){
        public void onAudioDevicesAdded(AudioDeviceInfo[] d){route();}
        public void onAudioDevicesRemoved(AudioDeviceInfo[] d){route();}
    };
    ContextDeck(Home home){
        h=home;
        signals=new Signals(h);
        audio=h.getSystemService(AudioManager.class);
        extra=h.stack(true);extra.setVisibility(View.GONE);h.base.addView(extra,-1,h.dp(66));
        counter=h.label("",12);counter.setVisibility(View.GONE);
        h.base.addView(counter,-2,h.dp(38));
        rail=h.stack(true);rail.setVisibility(View.GONE);h.base.addView(rail,-1,h.dp(56));
        h.press(counter,()->cycle(1));h.hold(counter,this::settings);
        counter.setPadding(h.dp(20),0,h.dp(20),0);
        counter.setOnTouchListener(new View.OnTouchListener(){
            float start;VelocityTracker velocity;
            public boolean onTouch(View v,MotionEvent e){
                int action=e.getActionMasked();
                if(action==MotionEvent.ACTION_DOWN){
                    if(velocity!=null)velocity.recycle();
                    velocity=VelocityTracker.obtain();start=e.getRawX();
                }
                if(velocity==null)return false;
                velocity.addMovement(e);
                float dx=e.getRawX()-start;
                if(action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_UP){
                    velocity.computeCurrentVelocity(1000);
                    float speed=velocity.getXVelocity();
                    velocity.recycle();velocity=null;
                    counter.animate().translationX(0).setDuration(150).start();
                    if(Math.abs(dx)>h.dp(10)){
                        if(action==MotionEvent.ACTION_UP&&Math.abs(dx+speed*.09f)>h.dp(26))cycle(dx<0?1:-1);
                        v.setPressed(false);v.cancelLongPress();return true;
                    }
                }else if(action==MotionEvent.ACTION_MOVE&&Math.abs(dx)>h.dp(10)){
                    v.cancelLongPress();
                    if(!h.prefs.getBoolean("calm",false))counter.setTranslationX(dx*.24f);
                }
                return false;
            }
        });
    }
    void start(){
        try{audio.registerAudioDeviceCallback(devices,h.main);registered=true;}catch(RuntimeException ignored){}
        signals.start();route();
    }
    void stop(){
        signals.stop();
        if(page.equals("Calendar")){extra.removeAllViews();fingerprint="";}
        if(registered)audio.unregisterAudioDeviceCallback(devices);
        registered=false;
    }
    void route(){
        if(!h.active)return;
        boolean plugged=false;
        try{
            for(AudioDeviceInfo output:audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)){
                int t=output.getType();
                if(t==AudioDeviceInfo.TYPE_WIRED_HEADPHONES||t==AudioDeviceInfo.TYPE_WIRED_HEADSET||
                    t==AudioDeviceInfo.TYPE_USB_HEADSET||t==AudioDeviceInfo.TYPE_BLUETOOTH_A2DP||
                    t==AudioDeviceInfo.TYPE_BLE_HEADSET)plugged=true;
            }
        }catch(RuntimeException ignored){}
        if(headset!=plugged)manualUntil=0;
        headset=plugged;refresh();
    }
    static final class Pick {
        final Apps.Entry app;
        final String reason;
        final double score;
        Pick(Apps.Entry e,String why,double weight){app=e;reason=why;score=weight;}
    }
    String previous;
    long previousAt;
    void learnNext(Apps.Entry next){
        signals.record(next.key);
        long now=SystemClock.elapsedRealtime();
        if(previous!=null&&!previous.equals(next.key)&&now-previousAt<600000){
            String key="pair."+previous+"|"+next.key;
            h.prefs.edit().putInt(key,Math.min(40,h.prefs.getInt(key,0)+1)).apply();
        }
        previous=next.key;previousAt=now;
    }
    List<Pick> picks(boolean search){
        List<Pick> result=new ArrayList<>();
        boolean learn=h.prefs.getBoolean("learn",false);
        int mode=h.prefs.getInt("mode",0);
        int hour=Calendar.getInstance().get(Calendar.HOUR_OF_DAY)/6;
        long now=System.currentTimeMillis();
        List<Apps.Entry> dock=h.apps.pins();
        Map<String,?> data=h.prefs.getAll();
        List<String> buckets=learn?signals.buckets():Collections.emptyList();
        for(Apps.Entry a:h.apps.all){
            if(Boolean.TRUE.equals(data.get("skip."+a.key))||(!search&&dock.contains(a)))continue;
            int category=h.apps.categories.assigned(a);
            double value=0;String why="";
            if(learn){
                Integer n=(Integer)data.get("rank."+hour+"."+a.key);
                Integer modeHits=(Integer)data.get("routine."+mode+"."+a.key);
                Long last=(Long)data.get("lastUsed."+a.key);
                double recent=Math.pow(.5,Math.max(0,now-(last==null?0:last))/604800000.0);
                value=recent*((n==null?0:n)*2+(modeHits==null?0:modeHits)+1);
                if(value>.1)why=n!=null?"At this time":"In "+Modes.names[mode];
                int best=0;
                for(String bucket:buckets){
                    Integer count=(Integer)data.get("context."+bucket+"."+a.key);
                    if(count==null||count<2)continue;
                    value+=recent*Math.min(16,count*2);
                    if(count>best){best=count;why=Signals.reason(bucket);}
                }
                if(a.component!=null&&signals.enabled("alertRank")&&signals.alerts.contains(a.component.getPackageName())){
                    value+=10;why="Recent alert";
                }
                if(previous!=null&&SystemClock.elapsedRealtime()-previousAt<600000){
                    Integer chain=(Integer)data.get("pair."+previous+"|"+a.key);
                    if(chain!=null&&chain>=2){value+=chain*6*recent;why="Usually next";}
                    if(a.key.equals(previous)&&!search)value=0;
                }
            }
            if(mode==1&&(category==6||category==8)){value+=4;why="Focus";}
            if(mode==2&&(category==7||category==3)){value+=4;why="Night";}
            if(headset&&category==3){value+=18;why="Headphones";}
            if(value>.1)result.add(new Pick(a,why,value));
        }
        result.sort((a,b)->Double.compare(b.score,a.score));
        return result;
    }
    void cycle(int direction){
        if(pages.size()<2)return;
        page=pages.get((pages.indexOf(page)+direction+pages.size())%pages.size());
        manualUntil=SystemClock.elapsedRealtime()+120000;
        counter.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        refresh();
    }
    void refresh(){
        if(h.apps==null)return;
        boolean enabled=h.prefs.getBoolean("stack",true)&&h.getResources().getConfiguration().screenHeightDp>=540;
        boolean media=h.player.slot.getChildCount()>0;
        boolean playing=media&&h.player.lastState==PlaybackState.STATE_PLAYING;
        boolean suggest=h.prefs.getBoolean("suggest",true)&&h.getResources().getConfiguration().screenHeightDp>=590;
        List<Pick> list=suggest?picks(false):Collections.emptyList();
        AlarmManager.AlarmClockInfo alarm=null;
        if(enabled)try{alarm=h.getSystemService(AlarmManager.class).getNextAlarmClock();}catch(RuntimeException ignored){}
        long due=alarm==null?0:alarm.getTriggerTime()-System.currentTimeMillis();
        long until=h.agenda.start-System.currentTimeMillis();
        boolean event=enabled&&h.agenda.title!=null&&h.agenda.enabled()&&until>0&&until<=3600000
            &&!h.getSystemService(android.app.KeyguardManager.class).isDeviceLocked();
        pages.clear();
        if(event&&until<=600000)pages.add("Calendar");
        if(playing)pages.add("Playing");
        if(due>0&&due<=3600000)pages.add("Alarm");
        if(event&&until>600000)pages.add("Calendar");
        if(!h.widgets.ids.isEmpty())pages.add("Widgets");
        if(media&&!playing)pages.add("Paused");
        if(pages.isEmpty())page="";
        else if(!pages.contains(page)||SystemClock.elapsedRealtime()>=manualUntil)page=pages.get(0);
        StringBuilder key=new StringBuilder(page).append(pages).append(h.accent).append(due/60000);
        if(event)key.append(h.agenda.id).append(h.agenda.title).append(until/60000);
        boolean showRail=suggest&&(!list.isEmpty()||signals.notes())&&
            (pages.isEmpty()||h.getResources().getConfiguration().screenHeightDp>=720);
        rail.setVisibility(showRail?View.VISIBLE:View.GONE);
        StringBuilder token=new StringBuilder().append(showRail).append(h.accent).append(signals.notes());
        for(Pick p:list)token.append(p.app.key).append(p.reason);
        if(!token.toString().equals(railKey)){
            railKey=token.toString();rail.removeAllViews();
            if(showRail){
                View star=h.apps.button(new Glyph(h,"spark",h.accent),"Suggestion settings",h.studio::learning);
                rail.addView(star,h.dp(42),h.dp(46));
                rail.addView(new FlowStrip(h,list,true),new LinearLayout.LayoutParams(0,-1,1));
                arrive(rail);
            }
            h.base.post(h::placeTime);
        }
        h.sky.invalidate();
        boolean player=page.equals("Playing")||page.equals("Paused");
        h.player.slot.setVisibility(player?View.VISIBLE:View.GONE);
        h.widgets.slot.setVisibility(page.equals("Widgets")?View.VISIBLE:View.GONE);
        if(key.toString().equals(fingerprint))return;
        fingerprint=key.toString();
        extra.removeAllViews();
        extra.setBackground(null);
        extra.setPadding(h.dp(12),0,h.dp(12),0);
        if(page.equals("Calendar")&&event){
            extra.addView(new Glyph(h,"calendar",h.accent),h.dp(22),h.dp(22));
            TextView label=h.label(h.agenda.title,15);
            label.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);label.setMaxLines(1);
            label.setEllipsize(android.text.TextUtils.TruncateAt.END);
            h.press(label,h.agenda::open);
            extra.addView(label,new LinearLayout.LayoutParams(0,-1,1));
            TextView remaining=h.label((1+(until-1)/60000)+" min",13);
            remaining.setTextColor(h.accent);h.press(remaining,h.agenda::open);
            extra.addView(remaining,-2,-1);
        }else if(page.equals("Alarm")&&alarm!=null){
            String time=android.text.format.DateFormat.getTimeFormat(h).format(new Date(alarm.getTriggerTime()));
            extra.addView(new Glyph(h,"clock",h.accent),h.dp(22),h.dp(22));
            TextView label=h.label("Alarm   "+time+"     ·     "+(1+(due-1)/60000)+" min",16);
            h.press(label,()->h.open(new Intent(AlarmClock.ACTION_SHOW_ALARMS)));
            extra.addView(label,-2,-1);
        }
        for(int i=0;i<extra.getChildCount();i++)if(extra.getChildAt(i) instanceof TextView)
            ((TextView)extra.getChildAt(i)).setShadowLayer(h.dp(6),0,1,0xdc000000);
        extra.setVisibility(extra.getChildCount()>0?View.VISIBLE:View.GONE);
        counter.setVisibility(pages.size()>1?View.VISIBLE:View.GONE);
        StringBuilder dots=new StringBuilder();
        for(String name:pages)dots.append(name.equals(page)?"  ━  ":"  •  ");
        counter.setText(dots.toString());counter.setContentDescription(page+". Next item");
        counter.setTextColor(Color.WHITE);counter.setShadowLayer(h.dp(4),0,1,Color.BLACK);
        View card=player?h.player.slot:page.equals("Widgets")?h.widgets.slot:extra;
        arrive(card);h.base.post(h::placeTime);
    }
    void arrive(View card){
        if(card.getVisibility()==View.VISIBLE&&!h.prefs.getBoolean("calm",false)){
            card.setAlpha(.45f);card.setTranslationY(h.dp(6));
            card.animate().alpha(1).translationY(0).setDuration(210).start();
        }
    }
    void feedback(Pick pick){
        Studio.Sheet s=h.studio.new Sheet(pick.app.title);
        String why=pick.reason;
        if(why.equals("Usually next"))why="You often open this after the last app you used.";
        else if(why.equals("At this time"))why="You often open this around this time of day.";
        else if(why.equals("Headphones"))why="Audio headphones are connected.";
        else if(why.equals("Recent alert"))why="This app has a recent notification.";
        else if(why.equals("Focus")||why.equals("Night")||why.startsWith("In "))why="Suggested in "+Modes.names[h.prefs.getInt("mode",0)]+".";
        else why="Based on your previous launches · "+why;
        s.note(why);
        s.item("Hide this suggestion",()->{h.prefs.edit().putBoolean("skip."+pick.app.key,true).apply();refresh();if(h.shelf.built)h.shelf.build();});
        s.item("App actions",()->h.apps.menu(pick.app,h.chip));s.show();
    }
    void settings(){
        Studio.Sheet s=h.studio.new Sheet("Smart stack");
        s.note("Tap the dots to move between playback, widgets, alarms and events. Swipe right on Home to see all widgets.");
        boolean on=h.prefs.getBoolean("stack",true);
        s.toggle("stack","Context cards",on,()->{
            h.prefs.edit().putBoolean("stack",!on).apply();h.agenda.poll();refresh();
        });
        if(on)s.toggle("calendar","Next event · calendar access",h.agenda.enabled(),h.agenda::toggle);
        boolean suggestions=h.prefs.getBoolean("suggest",true);
        s.toggle("spark","Home suggestions",suggestions,()->{h.prefs.edit().putBoolean("suggest",!suggestions).apply();refresh();});
        s.line("spark","Learning",h.studio::learning);
        s.line("play","Media & notifications",()->Playback.settings(h));
        s.line("cycle","Restore hidden suggestions",()->{
            SharedPreferences.Editor e=h.prefs.edit();
            for(String k:h.prefs.getAll().keySet())if(k.startsWith("skip."))e.remove(k);
            e.apply();refresh();
        });
        s.show();
    }
}
