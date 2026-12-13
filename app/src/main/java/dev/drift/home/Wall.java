package dev.drift.home;
import android.app.WallpaperColors;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.*;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;

public final class Wall extends WallpaperService {
    public Engine onCreateEngine(){ return new Mirror(); }
    final class Mirror extends Engine implements SharedPreferences.OnSharedPreferenceChangeListener {
        final Handler main=new Handler(Looper.getMainLooper());
        final SharedPreferences prefs=getSharedPreferences("drift",0);
        WallpaperColors palette;
        int generation;
        boolean ready;
        public void onCreate(SurfaceHolder holder){
            super.onCreate(holder);
            prefs.registerOnSharedPreferenceChangeListener(this);
        }
        public void onSharedPreferenceChanged(SharedPreferences p,String k){
            if("current".equals(k)) refresh();
        }
        public void onSurfaceChanged(SurfaceHolder holder,int format,int w,int h){
            super.onSurfaceChanged(holder,format,w,h);
            ready=true; refresh();
        }
        public void onSurfaceDestroyed(SurfaceHolder holder){
            ready=false; generation++; super.onSurfaceDestroyed(holder);
        }
        public void onDestroy(){
            generation++; prefs.unregisterOnSharedPreferenceChangeListener(this); super.onDestroy();
        }
        public WallpaperColors onComputeColors(){ return palette; }
        void refresh(){
            if(!ready)return;
            int version=++generation;
            Rect frame=new Rect(getSurfaceHolder().getSurfaceFrame());
            String id=prefs.getString("current","Ember");
            Library.io.execute(()->{
                Scene scene=new Scene(Wall.this,id,Math.max(1,frame.width()),Math.max(1,frame.height()));
                WallpaperColors colors=WallpaperColors.fromBitmap(scene.image);
                main.post(()->{
                    if(version!=generation || !ready)return;
                    SurfaceHolder holder=getSurfaceHolder();
                    Canvas canvas=holder.lockCanvas();
                    if(canvas!=null){
                        try{ Scene.cover(canvas,scene.image,255); }
                        finally{ holder.unlockCanvasAndPost(canvas); }
                    }
                    palette=colors; notifyColorsChanged();
                });
            });
        }
    }
}
