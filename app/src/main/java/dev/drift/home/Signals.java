package dev.drift.home;

import android.app.*;
import android.hardware.*;
import android.service.notification.StatusBarNotification;
import android.os.*;
import java.util.*;

/** Only coarse context buckets are learned. A short Home-visible sample, never a sensor history. */
final class Signals implements SensorEventListener {
    final Home h;
    final SensorManager manager;
    String light="",motion="";
    int samples,bumps,version;
    float previous;
    Set<String> alerts=Collections.emptySet();
    Signals(Home home){h=home;manager=h.getSystemService(SensorManager.class);}
    boolean enabled(String key){return h.prefs.getBoolean("learn",false)&&h.prefs.getBoolean(key,false);}
    boolean unlocked(){return h.active&&!h.getSystemService(KeyguardManager.class).isDeviceLocked();}
    void start(){
        stop();
        if(!unlocked())return;
        if(enabled("surroundings")&&manager!=null){
            samples=bumps=0;
            for(int type:new int[]{Sensor.TYPE_LIGHT,Sensor.TYPE_ACCELEROMETER}){
                Sensor device=manager.getDefaultSensor(type);
                if(device!=null)try{manager.registerListener(this,device,SensorManager.SENSOR_DELAY_UI);}catch(RuntimeException ignored){}
            }
            h.main.postDelayed(finish,1450);
        }
        notifications();
    }
    void stop(){
        version++;h.main.removeCallbacks(finish);h.main.removeCallbacks(read);
        if(manager!=null)manager.unregisterListener(this);
        alerts=Collections.emptySet();motion=light="";
    }
    public void onAccuracyChanged(Sensor device,int accuracy){}
    public void onSensorChanged(SensorEvent e){
        if(!h.active||!enabled("surroundings"))return;
        float[] v=e.values;
        if(e.sensor.getType()==Sensor.TYPE_LIGHT)light=v[0]<24?"dim":v[0]>750?"bright":"indoor";
        else{
            float g=(float)Math.sqrt(v[0]*v[0]+v[1]*v[1]+v[2]*v[2]);
            if(samples++>0&&Math.abs(g-previous)>1.35f)bumps++;
            previous=g;
        }
    }
    final Runnable finish=this::finishSampling;
    void finishSampling(){
        manager.unregisterListener(this);
        if(!unlocked()||!enabled("surroundings"))return;
        if(samples>=6)motion=bumps>=3?"moving":"still";
        h.deck.refresh();
    }
    void notifications(){
        h.main.removeCallbacks(read);
        if(enabled("alertRank")&&unlocked())h.main.postDelayed(read,260);
    }
    final Runnable read=this::updateAlerts;
    void updateAlerts(){
        int token=++version;
        Apps.worker.execute(()->{
            Set<String> next=new HashSet<>();
            try{
                Playback service=Playback.connected;
                StatusBarNotification[] active=service==null?null:service.getActiveNotifications();
                if(active!=null)for(StatusBarNotification item:active){
                    Notification n=item.getNotification();
                    if(!item.isOngoing()&&item.getUser().equals(android.os.Process.myUserHandle())
                            &&n.visibility!=Notification.VISIBILITY_SECRET&&(n.flags&Notification.FLAG_GROUP_SUMMARY)==0
                            &&System.currentTimeMillis()-item.getPostTime()<3600000)next.add(item.getPackageName());
                }
            }catch(RuntimeException ignored){}
            h.main.post(()->{
                if(token!=version||!unlocked()||!enabled("alertRank")||next.equals(alerts))return;
                alerts=next;h.deck.refresh();
            });
        });
    }
    List<String> buckets(){
        Calendar now=Calendar.getInstance();
        List<String> keys=new ArrayList<>();
        keys.add("day"+now.get(Calendar.DAY_OF_WEEK));
        if(enabled("surroundings")){
            if(!light.isEmpty())keys.add(light);
            if(!motion.isEmpty())keys.add(motion);
        }
        if(h.deck.headset)keys.add("audio");
        return keys;
    }
    void record(String id){
        if(!h.prefs.getBoolean("learn",false))return;
        android.content.SharedPreferences.Editor edit=h.prefs.edit();
        for(String bucket:buckets()){
            String key="context."+bucket+"."+id;
            edit.putInt(key,Math.min(60,h.prefs.getInt(key,0)+1));
        }
        edit.apply();
    }
    boolean notes(){
        if(!h.prefs.getBoolean("learn",false))return false;
        for(String key:buckets())if(h.prefs.getInt("context."+key+".notes",0)>=2)return true;
        return false;
    }
    static String reason(String key){
        if(key.startsWith("day"))return "On this weekday";
        switch(key){
            case "audio":return "Headphones";
            case "moving":return "In motion";
            case "still":return "At rest";
            case "bright":return "Bright light";
            case "dim":return "Low light";
            default:return "Indoor light";
        }
    }
}
