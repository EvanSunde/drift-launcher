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

/** One home slot shared by live playback, widgets, nearby alarms and relevant apps. */
final class ContextDeck {
    final Home h;
    final LinearLayout extra;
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
        audio=h.getSystemService(AudioManager.class);
        extra=h.stack(true);extra.setVisibility(View.GONE);h.base.addView(extra,-1,h.dp(66));
        counter=h.label("",12);counter.setVisibility(View.GONE);
        h.base.addView(counter,-2,h.dp(38));
        h.press(counter,()->cycle(1));h.hold(counter,this::settings);
    }
    void start(){
        try{audio.registerAudioDeviceCallback(devices,h.main);registered=true;}catch(RuntimeException ignored){}
        route();
    }
    void stop(){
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
        List<Pick> list=enabled?picks(false):Collections.emptyList();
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
        if(headset&&!list.isEmpty())pages.add("Apps");
        if(!h.widgets.ids.isEmpty())pages.add("Widgets");
        if(media&&!playing)pages.add("Paused");
        if(!headset&&!list.isEmpty())pages.add("Apps");
        if(pages.isEmpty())page="";
        else if(!pages.contains(page)||SystemClock.elapsedRealtime()>=manualUntil)page=pages.get(0);
        StringBuilder key=new StringBuilder(page).append(pages).append(h.accent).append(due/60000);
        if(event)key.append(h.agenda.id).append(h.agenda.title).append(until/60000);
        for(Pick p:list)key.append(p.app.key).append(p.reason);
        boolean player=page.equals("Playing")||page.equals("Paused");
        h.player.slot.setVisibility(player?View.VISIBLE:View.GONE);
        h.widgets.slot.setVisibility(page.equals("Widgets")?View.VISIBLE:View.GONE);
        if(key.toString().equals(fingerprint))return;
        fingerprint=key.toString();
        extra.removeAllViews();
        extra.setBackground(new Glass(h,h.accent,24,false));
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
        }else if(page.equals("Apps")){
            TextView title=h.label(list.get(0).reason,13);
            title.setTextColor(h.accent);title.setMaxLines(2);title.setPadding(0,0,0,0);
            h.press(title,this::settings);
            extra.addView(title,new LinearLayout.LayoutParams(0,-1,1));
            int limit=h.getResources().getConfiguration().screenWidthDp<360?3:4;
            for(int i=0;i<Math.min(limit,list.size());i++){
                Pick pick=list.get(i);
                ImageView icon=new ImageView(h);
                icon.setContentDescription(pick.app.title+" · "+pick.reason);
                int pad=h.dp(6);icon.setPadding(pad,pad,pad,pad);
                h.apps.bind(pick.app,icon);
                h.press(icon,()->h.apps.launch(pick.app));
                h.hold(icon,()->feedback(pick));
                extra.addView(icon,h.dp(53),h.dp(53));
            }
            extra.setPadding(h.dp(8),0,h.dp(8),0);
        }
        extra.setVisibility(extra.getChildCount()>0?View.VISIBLE:View.GONE);
        counter.setVisibility(pages.size()>1?View.VISIBLE:View.GONE);
        counter.setText(page+"    "+(pages.indexOf(page)+1)+" / "+pages.size()+"   ›");
        counter.setTextColor(Color.WHITE);counter.setShadowLayer(h.dp(4),0,1,Color.BLACK);
        View card=player?h.player.slot:page.equals("Widgets")?h.widgets.slot:extra;
        if(card.getVisibility()==View.VISIBLE&&!h.prefs.getBoolean("calm",false)){
            card.setAlpha(.45f);card.setTranslationY(h.dp(6));
            card.animate().alpha(1).translationY(0).setDuration(210).start();
        }
        h.base.post(h::placeTime);
    }
    void feedback(Pick pick){
        Studio.Sheet s=h.studio.new Sheet(pick.app.title);
        String why=pick.reason;
        if(why.equals("Usually next"))why="You often open this after the last app you used.";
        else if(why.equals("At this time"))why="You often open this around this time of day.";
        else if(why.equals("Headphones"))why="Audio headphones are connected.";
        else why="Suggested in "+Modes.names[h.prefs.getInt("mode",0)]+".";
        s.note(why);
        s.item("Hide this suggestion",()->{h.prefs.edit().putBoolean("skip."+pick.app.key,true).apply();refresh();});
        s.item("App actions",()->h.apps.menu(pick.app,h.chip));s.show();
    }
    void settings(){
        Studio.Sheet s=h.studio.new Sheet("Smart stack");
        s.note("Playback, upcoming alarms, headphones and your workspace can bring a card forward. Tap the counter to cycle. Your choice stays for two minutes.");
        boolean on=h.prefs.getBoolean("stack",true);
        s.toggle("stack","Context cards",on,()->{
            h.prefs.edit().putBoolean("stack",!on).apply();h.agenda.poll();refresh();
        });
        if(on)s.toggle("calendar","Next event · calendar access",h.agenda.enabled(),h.agenda::toggle);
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
