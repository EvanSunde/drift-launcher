package dev.drift.home;

import android.Manifest;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;
import android.provider.CalendarContract.Instances;

/** Look up one upcoming timed event only while Home is active. Never persist event data. */
final class Agenda {
    static final int REQUEST=215;
    final Home h;
    boolean busy;
    long id,start,next;
    String title;
    int generation;
    Agenda(Home home){h=home;}
    boolean allowed(){
        return h.checkSelfPermission(Manifest.permission.READ_CALENDAR)==PackageManager.PERMISSION_GRANTED;
    }
    boolean enabled(){return h.prefs.getBoolean("agenda",false)&&allowed();}
    void toggle(){
        if(!allowed()){h.requestPermissions(new String[]{Manifest.permission.READ_CALENDAR},REQUEST);return;}
        set(!enabled());
    }
    void set(boolean on){
        h.prefs.edit().putBoolean("agenda",on).apply();reset();poll();h.deck.refresh();
    }
    void reset(){generation++;busy=false;title=null;start=next=0;}
    void poll(){
        long now=System.currentTimeMillis();
        if(!h.active||!enabled()||!h.prefs.getBoolean("stack",true)||busy||now<next)return;
        busy=true;int task=++generation;next=now+55000;
        Library.io.execute(()->{
            long key=0,when=0;String name=null;
            Uri.Builder window=Instances.CONTENT_URI.buildUpon();
            ContentUris.appendId(window,now);ContentUris.appendId(window,now+3600000);
            try(Cursor c=h.getContentResolver().query(window.build(),new String[]{Instances.EVENT_ID,Instances.BEGIN,Instances.TITLE},
                    Instances.ALL_DAY+"=0 AND "+Instances.VISIBLE+"=1 AND "+Instances.BEGIN+">=? AND "+
                    Instances.SELF_ATTENDEE_STATUS+"!=2",new String[]{Long.toString(now)},Instances.BEGIN+" ASC")){
                if(c!=null&&c.moveToFirst()){
                    key=c.getLong(0);when=c.getLong(1);name=c.getString(2);
                    if(name==null||name.trim().isEmpty())name="Calendar event";
                }
            }catch(RuntimeException ignored){}
            long target=key,at=when;String label=name;
            h.main.post(()->{
                if(task!=generation)return;
                busy=false;
                if(!h.active||!enabled())return;
                id=target;start=at;title=label;h.deck.refresh();
            });
        });
    }
    void open(){
        h.open(new Intent(Intent.ACTION_VIEW,ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI,id))
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME,start));
    }
}
