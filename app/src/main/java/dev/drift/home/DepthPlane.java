package dev.drift.home;
import android.graphics.*;
import android.animation.ValueAnimator;

/** Cache a foreground plate once. Reversible drawer motion needs only a transformed bitmap. */
final class DepthPlane {
    final Home h;
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    final RectF dest=new RectF();
    Bitmap mask,plate;
    final float[] profile=new float[25];
    void sample(Scene scene,Bitmap mask){
        for(int i=0;i<25;i++){
            if(mask==null){
                float[] line=scene.ridge.line;
                profile[i]=Math.max(.05f,Math.min(1,(.59f-line[(line.length-1)*i/24])*3.3f));
            }else{
                int x=(mask.getWidth()-1)*i/24,steps=0;
                while(steps<40&&Color.alpha(mask.getPixel(x,(mask.getHeight()-1)*steps/40))<128)steps++;
                profile[i]=1-steps/40f;
            }
        }
        for(int j=0;j<2;j++)for(int i=1;i<24;i++)
            profile[i]=.25f*(profile[i-1]+profile[i+1])+.5f*profile[i];
    }
    Scene source;
    int generation;
    float reveal;
    ValueAnimator fade;
    DepthPlane(Home home){h=home;}
    static Bitmap cut(Scene scene,Bitmap mask){
        int w=mask.getWidth(),height=mask.getHeight();
        float ratio=Math.min(1,1152f/Math.max(scene.image.getWidth(),scene.image.getHeight()));
        w=Math.max(1,(int)(scene.image.getWidth()*ratio));height=Math.max(1,(int)(scene.image.getHeight()*ratio));
        Bitmap out=Bitmap.createBitmap(w,height,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(out);
        Paint p=new Paint(Paint.FILTER_BITMAP_FLAG);
        Rect dest=new Rect(0,0,w,height);
        c.drawBitmap(scene.image,null,dest,p);
        p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        c.drawBitmap(mask,null,dest,p);
        out.prepareToDraw();return out;
    }
    void bind(Scene scene,Bitmap shape){
        if(source==scene&&mask==shape)return;
        source=scene;mask=shape;plate=null;sample(scene,shape);
        if(fade!=null)fade.cancel();
        int request=++generation;
        reveal=shape==null?1:0;
        if(shape==null){h.sky.invalidate();return;}
        Library.io.execute(()->{
            Bitmap bitmap=cut(scene,shape);
            h.main.post(()->{
                if(request!=generation||h.isDestroyed())return;
                plate=bitmap;
                fade=ValueAnimator.ofFloat(0,1);
                fade.setDuration(h.prefs.getBoolean("calm",false)?0:390);
                fade.addUpdateListener(a->{reveal=(float)a.getAnimatedValue();h.clock.invalidate();h.sky.invalidate();});
                fade.start();
            });
        });
    }
    void draw(Canvas c,float openness,float softness,float crossfade){
        if(plate==null||source!=h.sky.shown)return;
        int w=c.getWidth(),height=c.getHeight();
        float t=openness*openness*(3-2*openness);
        float motion=h.prefs.getBoolean("calm",false)?0:t;
        float enter=h.prefs.getBoolean("calm",false)?0:Math.max(h.wake,Math.max(1-crossfade,1-reveal));
        float scale=1+.033f*motion+.028f*enter;
        float dy=(-motion*.026f+enter*.011f)*height;
        dest.set(w*(1-scale)/2,height*(1-scale)/2+dy,w*(1+scale)/2,height*(1+scale)/2+dy);
        paint.setAlpha(Math.round(255*reveal*crossfade*Math.min(1,softness+openness*2.25f+enter*3)*(1-t*.34f)));
        c.drawBitmap(plate,null,dest,paint);
    }
}
