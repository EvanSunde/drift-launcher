package dev.drift.home;
import android.app.WallpaperColors;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.*;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;

public final class Wall extends WallpaperService {
    // The service and Home share a process. Hold only the current bitmap, never the activity.
    static volatile Scene latest;
    public Engine onCreateEngine(){return new Mirror();}
    final class Mirror extends Engine implements SharedPreferences.OnSharedPreferenceChangeListener {
        final Handler main=new Handler(Looper.getMainLooper());
        final SharedPreferences prefs=getSharedPreferences("drift",0);
        WallpaperColors palette;
        int generation;
        boolean ready;
        Scene last;
        public void onCreate(SurfaceHolder holder){
            super.onCreate(holder);prefs.registerOnSharedPreferenceChangeListener(this);
        }
        public void onSharedPreferenceChanged(SharedPreferences p,String k){
            if("current".equals(k))refresh();
        }
        public void onSurfaceChanged(SurfaceHolder holder,int format,int w,int h){
            super.onSurfaceChanged(holder,format,w,h);
            ready=true;refresh();
        }
        public void onSurfaceRedrawNeeded(SurfaceHolder holder){
            super.onSurfaceRedrawNeeded(holder);
            draw();
        }
        public void onVisibilityChanged(boolean visible){
            if(visible&&ready){
                if(last==null||!last.id.equals(prefs.getString("current","Ember")))refresh();
                else draw();
            }
        }
        public void onSurfaceDestroyed(SurfaceHolder holder){
            ready=false;generation++;super.onSurfaceDestroyed(holder);
        }
        public void onDestroy(){
            ready=false;generation++;last=null;prefs.unregisterOnSharedPreferenceChangeListener(this);super.onDestroy();
        }
        public WallpaperColors onComputeColors(){return palette;}
        void draw(){
            if(!ready)return;
            Scene current=last!=null?last:latest;
            SurfaceHolder holder=getSurfaceHolder();
            if(!holder.getSurface().isValid())return;
            try{
                Canvas canvas=holder.lockCanvas();
                if(canvas!=null){
                    try{
                        if(current==null)canvas.drawColor(prefs.getInt("wallShade",0xff29263b));
                        else Scene.cover(canvas,current.image,255);
                    }finally{holder.unlockCanvasAndPost(canvas);}
                }
            }catch(IllegalStateException|IllegalArgumentException ignored){}
        }
        void refresh(){
            if(!ready)return;
            int version=++generation;
            Rect frame=new Rect(getSurfaceHolder().getSurfaceFrame());
            String id=prefs.getString("current","Ember");
            Scene cached=latest;
            if(cached!=null&&id.equals(cached.id)&&!cached.failed)last=cached;
            draw();
            Scene retained=last;
            if(retained!=null&&retained.id.equals(id)&&palette!=null&&retained==paletteSource)return;
            Library.io.execute(()->{
                Scene scene=retained!=null&&retained.id.equals(id)&&!retained.failed?retained:
                    new Scene(Wall.this,id,Math.max(1,frame.width()),Math.max(1,frame.height()));
                WallpaperColors colors=WallpaperColors.fromBitmap(scene.image);
                main.post(()->{
                    if(version!=generation||!ready)return;
                    last=paletteSource=scene;latest=scene;draw();palette=colors;notifyColorsChanged();
                });
            });
        }
        Scene paletteSource;
    }
}
