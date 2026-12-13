package dev.drift.home;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.*;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;

final class CollectionsSheet {
    final Home h;
    static final ExecutorService worker=Executors.newSingleThreadExecutor();
    static final android.util.LruCache<String,Bitmap> thumbs=new android.util.LruCache<>(36);
    static final String[] keys={"picked","folder","folderItems","excluded","current"};
    CollectionsSheet(Home h){this.h=h;}

    static void snapshot(SharedPreferences p,String name){
        SharedPreferences.Editor edit=p.edit();
        Set<String> saved=new HashSet<>(p.getStringSet("savedLists",Collections.emptySet()));
        saved.add(name);
        for(String k:keys)edit.putString("list."+name+"."+k,p.getString(k,null));
        edit.putStringSet("savedLists",saved).putString("playlistName",name).apply();
    }
    static void restore(Library lib,String name){
        SharedPreferences p=lib.prefs;
        SharedPreferences.Editor e=p.edit();
        for(String k:keys)e.putString(k,p.getString("list."+name+"."+k,null));
        e.putString("playlistName",name).remove("previous").remove("seen").putLong("last",System.currentTimeMillis()).apply();
        lib.current=p.getString("current","Ember");lib.reload();lib.scan();lib.step(0,null);
    }
    void save(){
        EditText t=new EditText(h);t.setHint("Playlist name");t.setSingleLine();
        t.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(32)});
        t.setText(h.prefs.getString("playlistName",""));t.selectAll();
        new AlertDialog.Builder(h).setTitle("Save current playlist").setView(t)
            .setNegativeButton("Cancel",null).setPositiveButton("Save",(dialog,which)->{
                String name=t.getText().toString().trim();
                if(name.isEmpty()){h.say("Enter a playlist name");return;}
                Runnable store=()->{snapshot(h.prefs,name);h.say("Saved "+name);};
                if(h.prefs.getStringSet("savedLists",Collections.emptySet()).contains(name))
                    new AlertDialog.Builder(h).setMessage("Replace "+name+"?").setNegativeButton("Cancel",null)
                        .setPositiveButton("Replace",(d,i)->store.run()).show();
                else store.run();
            }).show();
    }
    void open(){
        Studio.Sheet s=h.studio.new Sheet("Saved playlists");
        s.note("Save your current selection before switching. The photos stay in their original folders.");
        s.item("Save current playlist",this::save);
        TreeSet<String> list=new TreeSet<>(h.prefs.getStringSet("savedLists",Collections.emptySet()));
        for(String name:list){
            LinearLayout row=h.stack(true);
            TextView label=h.label(name,16);label.setGravity(Gravity.CENTER_VERTICAL);
            h.press(label,()->{s.dialog.dismiss();h.change(l->restore(l,name),true);});
            row.addView(label,new LinearLayout.LayoutParams(0,-1,1));
            row.addView(h.apps.button(new Glyph(h,"close",h.accent),"Delete "+name,()->
                new AlertDialog.Builder(h).setMessage("Remove "+name+" from saved playlists? Your photos will stay on the device.")
                    .setNegativeButton("Cancel",null).setPositiveButton("Remove",(d,i)->{
                        list.remove(name);SharedPreferences.Editor e=h.prefs.edit();
                        for(String k:keys)e.remove("list."+name+"."+k);
                        e.putStringSet("savedLists",list).apply();s.dialog.dismiss();open();
                    }).show()),h.dp(48),h.dp(48));
            s.body.addView(row,-1,h.dp(54));
        }
        s.show();
    }
    void grid(Studio.Sheet s){
        List<String> snapshot=new ArrayList<>(h.playlist);
        GridView grid=new GridView(h);grid.setNumColumns(3);
        grid.setVerticalSpacing(h.dp(8));grid.setHorizontalSpacing(h.dp(8));
        grid.setAdapter(new BaseAdapter(){
            public int getCount(){return snapshot.size();}
            public Object getItem(int i){return snapshot.get(i);}
            public long getItemId(int i){return i;}
            public View getView(int i,View recycled,ViewGroup parent){
                ImageView v=recycled==null?new ImageView(h):(ImageView)recycled;
                String id=snapshot.get(i);
                v.setLayoutParams(new AbsListView.LayoutParams(-1,h.dp(120)));
                v.setScaleType(ImageView.ScaleType.CENTER_CROP);
                v.setBackground(h.pill(0x20ffffff,16));v.setClipToOutline(true);
                v.setContentDescription("Wallpaper "+(i+1)+(id.equals(h.current)?", current":""));
                android.graphics.drawable.GradientDrawable stroke=h.pill(Color.TRANSPARENT,16);
                stroke.setStroke(id.equals(h.current)?h.dp(4):1,id.equals(h.current)?h.accent:0x30ffffff);
                v.setForeground(stroke);
                Bitmap b=thumbs.get(id);v.setImageBitmap(b);v.setTag(id);
                if(b==null)worker.execute(()->{
                    if(h.isDestroyed())return;
                    Bitmap image=thumbs.get(id);
                    if(image==null){
                        try{
                            int sample=Library.art.indexOf(id);
                            if(sample>=0)image=Scene.landscape(sample,140,255);
                            else image=ImageDecoder.decodeBitmap(ImageDecoder.createSource(h.getContentResolver(),Uri.parse(id)),(dec,info,src)->{
                                int w=info.getSize().getWidth(),height=info.getSize().getHeight();
                                float scale=Math.min(1f,320f/Math.max(w,height));
                                dec.setTargetSize(Math.max(1,(int)(w*scale)),Math.max(1,(int)(height*scale)));
                            });
                            thumbs.put(id,image);
                        }catch(Exception e){return;}
                    }
                    Bitmap result=image;
                    h.main.post(()->{if(v.getTag()==id)v.setImageBitmap(result);});
                });
                return v;
            }
        });
        grid.setOnItemClickListener((parent,v,i,id)->{
            s.dialog.dismiss();h.change(l->l.step(0,snapshot.get(i)),true);
        });
        grid.setOnTouchListener((v,e)->{v.getParent().requestDisallowInterceptTouchEvent(true);return false;});
        s.body.addView(grid,-1,h.dp(Math.min(265,128*((snapshot.size()+2)/3))));
    }
}
