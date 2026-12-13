package dev.drift.home;

import android.app.TimePickerDialog;
import android.content.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Keep existing v0.2 preference keys as the active working copy. */
final class Modes {
    static final String[] names={"Everyday","Focus","Night"};
    static final String[] fields={"pins","favorites","clock","bold","soft","picked","folderItems",
        "excluded","folder","seen","current","previous","minutes","shuffle","last","columns","playlistName"};
    final Home h;
    Modes(Home home){h=home;}
    static void put(SharedPreferences.Editor edit,String key,Object value){
        if(value==null)edit.remove(key);
        else if(value instanceof String)edit.putString(key,(String)value);
        else if(value instanceof Boolean)edit.putBoolean(key,(Boolean)value);
        else if(value instanceof Integer)edit.putInt(key,(Integer)value);
        else if(value instanceof Long)edit.putLong(key,(Long)value);
    }
    static void activate(Library lib,int destination){
        SharedPreferences p=lib.prefs;
        int current=p.getInt("mode",0);
        if(current==destination)return;
        Map<String,?> values=p.getAll();
        SharedPreferences.Editor edit=p.edit();
        boolean created=p.getBoolean("saved."+destination,false);
        for(String field:fields){
            put(edit,"mode."+current+"."+field,values.get(field));
            if(created)put(edit,field,values.get("mode."+destination+"."+field));
        }
        if(!created){
            edit.putInt("soft",destination==2?42:destination==1?22:0);
            edit.putString("playlistName",names[destination]);
        }
        edit.putBoolean("saved."+current,true).putInt("mode",destination).apply();
        lib.current=p.getString("current","Ember");
        lib.reload();lib.schedule(p.getInt("minutes",0));
    }
    static int scheduled(SharedPreferences p,int minute){
        int best=1441,selected=0;
        for(int i=0;i<names.length;i++){
            int at=p.getInt("at."+i,new int[]{420,540,1320}[i]);
            int elapsed=(minute-at+1440)%1440;
            if(elapsed<best){best=elapsed;selected=i;}
        }
        return selected;
    }
    static void check(Library l){
        if(l.prefs.getBoolean("automatic",false)){
            Calendar now=Calendar.getInstance();
            activate(l,scheduled(l.prefs,now.get(Calendar.HOUR_OF_DAY)*60+now.get(Calendar.MINUTE)));
        }
    }
    void show(){
        Studio.Sheet s=h.studio.new Sheet("Workspaces");
        int current=h.prefs.getInt("mode",0);
        s.note("Each workspace remembers its dock, pins, playlist, rotation and clock. A new workspace starts with your current setup.");
        s.row();
        for(int i=0;i<names.length;i++){
            int n=i;
            s.tile(new String[]{"home","grid","clock"}[i],(i==current?"✓ ":"")+names[i],()->{
                h.prefs.edit().putBoolean("automatic",false).apply();
                h.change(l->activate(l,n),false);
            });
        }
        boolean auto=h.prefs.getBoolean("automatic",false);
        s.item("Daily schedule     "+(auto?"On":"Off"),()->{
            h.prefs.edit().putBoolean("automatic",!auto).apply();
            h.change(Modes::check,false);show();
        });
        if(auto){
            for(int i=0;i<names.length;i++){
                int n=i,t=h.prefs.getInt("at."+i,new int[]{420,540,1320}[i]);
                s.item(String.format(Locale.getDefault(),"%02d:%02d     %s",t/60,t%60,names[i]),()->
                    new TimePickerDialog(h,(v,hour,m)->{
                        h.prefs.edit().putInt("at."+n,hour*60+m).apply();
                        h.change(Modes::check,false);show();
                    },t/60,t%60,true).show());
            }
            s.note("Choosing a workspace manually pauses the schedule. Changes apply when Drift checks the time or returns home.");
        }
        s.show();
    }
}
