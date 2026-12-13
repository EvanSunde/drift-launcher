package dev.drift.home;

import android.graphics.*;
import android.os.SystemClock;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.segmentation.subject.*;
import java.nio.FloatBuffer;
import java.util.concurrent.*;
import java.util.*;

/** One model task at a time. The most recent scene wins, even after a fast shuffle. */
final class DepthEngine {
    static final ExecutorService worker=Executors.newSingleThreadExecutor();
    static final android.util.LruCache<String,Bitmap> cache=new android.util.LruCache<>(6);
    final Home h;
    Scene running;
    long retry;
    String failedKey;
    Scene pending;
    int generation;
    void disable(){
        generation++;pending=null;state="Automatic depth off";
        cache.evictAll();
    }
    String state="Waiting for photo";
    DepthEngine(Home home){h=home;}
    static Bitmap confidence(FloatBuffer raw,int width,int height){
        if(raw==null||raw.capacity()<width*height)return null;
        FloatBuffer scores=raw.duplicate();scores.rewind();
        int[] rgba=new int[width*height];
        int active=0;
        for(int i=0;i<rgba.length;i++){
            float t=Math.max(0,Math.min(1,(scores.get()-.25f)*2));
            if(t>.5f)active++;
            rgba[i]=Math.round(255*t*t*(3-2*t))<<24;
        }
        if(active<rgba.length/120 || active>rgba.length*.94f)return null;
        return Bitmap.createBitmap(rgba,width,height,Bitmap.Config.ARGB_8888);
    }
    static String key(Scene scene){
        return scene.id+"@"+scene.image.getWidth()+"x"+scene.image.getHeight()+"-"+scene.accent;
    }
    void detect(Scene scene,boolean explicit){
        if(scene==null||scene.failed)return;
        if(running!=null){
            if(explicit){pending=scene;h.say("Detection queued");}
            return;
        }
        if(!explicit&&(!h.prefs.getBoolean("ml",true)||Library.art.contains(scene.id)
            ||h.prefs.contains("mask."+scene.id)||!h.prefs.getBoolean("depth."+scene.id,true)
            ||(key(scene).equals(failedKey)&&SystemClock.elapsedRealtime()<retry)))return;
        int request=generation;
        String originalEdit=h.prefs.getString("mask."+scene.id,null);
        boolean originallyOn=h.prefs.getBoolean("depth."+scene.id,true);
        if(!explicit&&cache.get(key(scene))!=null){state="Subject ready";return;}
        state="Detecting subject…";running=scene;
        if(explicit)h.say("Detecting subject with ML Kit…");
        worker.execute(()->{
            Bitmap mask=null;boolean failed=false;
            try{
                float scale=Math.min(1,960f/Math.max(scene.image.getWidth(),scene.image.getHeight()));
                Bitmap input=Bitmap.createScaledBitmap(scene.image,Math.max(1,Math.round(scene.image.getWidth()*scale)),
                    Math.max(1,Math.round(scene.image.getHeight()*scale)),true);
                SubjectSegmenterOptions options=new SubjectSegmenterOptions.Builder().enableForegroundConfidenceMask().build();
                SubjectSegmenter model=SubjectSegmentation.getClient(options);
                try{
                    SubjectSegmentationResult result=com.google.android.gms.tasks.Tasks.await(
                        model.process(InputImage.fromBitmap(input,0)),35,TimeUnit.SECONDS);
                    mask=confidence(result.getForegroundConfidenceMask(),input.getWidth(),input.getHeight());
                }finally{model.close();}
            }catch(Exception|LinkageError error){failed=true;}
            Bitmap output=mask;boolean unavailable=failed;
            h.main.post(()->{
                running=null;
                if(h.isDestroyed())return;
                Scene queued=pending;pending=null;
                if(queued!=null&&queued==h.sky.shown){detect(queued,true);return;}
                if(request!=generation){detect(h.sky.shown,false);return;}
                if(output!=null)cache.put(key(scene),output);
                if(scene!=h.sky.shown){detect(h.sky.shown,false);return;}
                if(output==null){
                    failedKey=key(scene);retry=SystemClock.elapsedRealtime()+(unavailable?60000:300000);
                    state=unavailable?"Model unavailable · retry online":"No clear subject · try manual editing";
                }else{
                    state="Subject ready";retry=0;
                    if(explicit&&originallyOn==h.prefs.getBoolean("depth."+scene.id,true)
                        &&Objects.equals(originalEdit,h.prefs.getString("mask."+scene.id,null)))h.prefs.edit().remove("mask."+scene.id).putBoolean("depth."+scene.id,true).putBoolean("ml",true).apply();
                    h.updateChip();
                }
                if(explicit)h.say(state);
            });
        });
    }
}
