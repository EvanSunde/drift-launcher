package dev.drift.home;

import android.app.job.*;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import org.json.JSONArray;
import java.util.*;
import java.util.concurrent.*;

final class Library {
    static final ExecutorService io = Executors.newSingleThreadExecutor();
    static final List<String> art = Arrays.asList("Ember","Lagoon","Iris");
    final Context context;
    final SharedPreferences prefs;
    final List<String> list = new ArrayList<>();
    String current, error;
    Library(Context c) {
        context=c.getApplicationContext();
        prefs=context.getSharedPreferences("drift",0);
        current=prefs.getString("current","Ember");
        reload();
    }
    List<String> read(String key) {
        List<String> out=new ArrayList<>();
        try {
            JSONArray a=new JSONArray(prefs.getString(key,"[]"));
            for(int i=0;i<a.length();i++) out.add(a.getString(i));
        } catch(Exception ignored){}
        return out;
    }
    void save(String key,Collection<String> values) {
        prefs.edit().putString(key,new JSONArray(values).toString()).apply();
    }
    void reload() {
        LinkedHashSet<String> all=new LinkedHashSet<>(read("picked"));
        all.addAll(read("folderItems"));
        all.removeAll(read("excluded"));
        list.clear();
        list.addAll(all.isEmpty()?art:all);
    }
    // All mutations are serialized on io. Keep the previous index on provider failure.
    void scan() {
        String folder=prefs.getString("folder","");
        if(folder.isEmpty()) return;
        Uri root=Uri.parse(folder);
        List<String> images=new ArrayList<>();
        try {
            Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(root,DocumentsContract.getTreeDocumentId(root));
            String[] cols={Document.COLUMN_DOCUMENT_ID,Document.COLUMN_MIME_TYPE};
            try(Cursor rows=context.getContentResolver().query(children,cols,null,null,null)){
                if(rows==null) throw new IllegalStateException();
                while(rows.moveToNext()){
                    String mime=rows.getString(1);
                    if(mime!=null && mime.startsWith("image/"))
                        images.add(DocumentsContract.buildDocumentUriUsingTree(root,rows.getString(0)).toString());
                }
            }
            Collections.sort(images);
            if(!images.equals(read("folderItems"))) save("folderItems",images);
            if(images.isEmpty()) error="No pictures in this folder yet";
        }catch(Exception e){ error="Folder unavailable. Choose it again to restore access."; }
        reload();
    }
    void step(int direction, String select) {
        Set<String> seen=new HashSet<>(read("seen"));
        seen.retainAll(list);
        if(list.contains(current)) seen.add(current);
        String next=select;
        int i=list.indexOf(current);
        if(direction<0){
            String prev=prefs.getString("previous","");
            next=list.contains(prev)?prev:list.get((Math.max(i,0)+list.size()-1)%list.size());
        } else if(direction>0) {
            next=QueuePolicy.next(list,current,seen,direction==2||prefs.getBoolean("shuffle",true));
        }
        if(next==null || !list.contains(next)) next=i<0?list.get(0):current;
        if(!next.equals(current)){
            seen.add(next);
            save("seen",seen);
            prefs.edit().putString("previous",current).putString("current",next)
                .putLong("last",System.currentTimeMillis()).apply();
            current=next;
        }
    }
    void tick(){
        Modes.check(this);
        scan();
        boolean due=QueuePolicy.due(System.currentTimeMillis(),prefs.getLong("last",0),prefs.getInt("minutes",0));
        step(due && list.contains(current)?1:0,null);
    }
    void schedule(int minutes){
        prefs.edit().putInt("minutes",minutes).putLong("last",System.currentTimeMillis()).apply();
        JobScheduler jobs=context.getSystemService(JobScheduler.class);
        if(minutes==0) jobs.cancel(81);
        else jobs.schedule(new JobInfo.Builder(81,new ComponentName(context,Rotation.class))
                .setPeriodic(15*60000L).setPersisted(true).build());
    }
}
