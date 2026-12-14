package dev.drift.home;
import android.graphics.*;
import android.widget.TextClock;
import java.util.Arrays;

/** Follow one continuous contrast edge. Intended for hills and skylines. */
final class Ridge {
    final float[] line;
    final float level;
    Ridge(Bitmap scene){
        int w=192,h=320;
        Bitmap sample=Bitmap.createScaledBitmap(scene,w,h,true);
        int[] pixels=new int[w*h];
        sample.getPixels(pixels,0,w,0,0,w,h);
        int min=h/4,max=3*h/5;
        int[][] prev=new int[w][h];
        float[] last=new float[h],now=new float[h];
        for(int x=0;x<w;x++){
            for(int y=min;y<=max;y++){
                int a=pixels[(y-1)*w+x],b=pixels[(y+1)*w+x];
                float contrast=Math.abs(Color.red(a)-Color.red(b))+Math.abs(Color.green(a)-Color.green(b))
                    +Math.abs(Color.blue(a)-Color.blue(b));
                float best=last[y];int from=y;
                for(int j=Math.max(min,y-3);j<=Math.min(max,y+3);j++){
                    float value=last[j]-Math.abs(j-y)*7;
                    if(value>best){best=value;from=j;}
                }
                now[y]=best+Math.min(175,contrast)-Math.abs(y-h*.46f)*.27f;
                prev[x][y]=from;
            }
            float[] swap=last;last=now;now=swap;
        }
        int y=min;
        for(int j=min;j<=max;j++)if(last[j]>last[y])y=j;
        line=new float[w];
        for(int x=w-1;x>=0;x--){line[x]=y/(float)h;y=prev[x][y];}
        float[] sorted=line.clone();Arrays.sort(sorted);
        level=sorted[w/2];
    }

    static final class Clock extends TextClock {
        final Home h;
        final Path clip=new Path();
        final Paint erase=new Paint(Paint.FILTER_BITMAP_FLAG);
        Bitmap mask;
        float heightFraction;
        String previous;
        Bitmap lastAuto;
        void load(String key){
            String encoded=h.prefs.getString("mask."+key,"");
            Bitmap auto=h.prefs.getBoolean("ml",true)&&h.sky.shown!=null?DepthEngine.cache.get(DepthEngine.key(h.sky.shown)):null;
            if(encoded.equals(previous)&&auto==lastAuto)return;
            lastAuto=auto;
            previous=encoded;
            java.util.BitSet bits=Subject.load(h,key);
            mask=bits.isEmpty()?auto:Subject.bitmap(bits,Color.BLACK);
            if(mask!=null){
                int y=0;
                for(;y<mask.getHeight();y+=2){
                    int solid=0;
                    for(int x=0;x<mask.getWidth();x+=4)if(Color.alpha(mask.getPixel(x,y))>110)solid++;
                    if(solid>mask.getWidth()/75)break;
                }
                heightFraction=Math.max(.2f,Math.min(.62f,y/(float)mask.getHeight()+.045f));
                erase.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OUT));
            }
        }
        Clock(Home home){super(home);h=home;}
        protected void onDraw(Canvas c){
            Scene scene=h.sky.shown;
            if(scene==null || !h.depth || h.progress>.38f || h.root.getWidth()==0){
                h.design.draw(c,this);return;
            }
            if(mask!=null){
                int saved=c.saveLayer(0,0,getWidth(),getHeight(),null);
                h.design.draw(c,this);
                erase.setAlpha((int)(255*h.plane.reveal*Math.max(0,1-h.progress/.38f)*Math.min(1,.25f/Math.max(.25f,h.design.maskCoverage))));
                c.drawBitmap(mask,null,new Rect(-getLeft(),-getTop()-(int)getTranslationY(),h.root.getWidth()-getLeft(),h.root.getHeight()-getTop()-(int)getTranslationY()),erase);
                c.restoreToCount(saved);return;
            }
            if(!h.prefs.getBoolean("depth."+h.current,false)){h.design.draw(c,this);return;}
            clip.rewind();clip.moveTo(0,0);
            float[] ys=scene.ridge.line;
            float shift=getHeight()*h.progress;
            for(int i=0;i<ys.length;i++){
                float x=i*h.root.getWidth()/(ys.length-1f)-getLeft();
                // Keep the top of each digit intact, even on a steep slope.
                float y=Math.max(.71f*getHeight(),ys[i]*h.root.getHeight()-getTop())+shift;
                clip.lineTo(x,y);
            }
            clip.lineTo(getWidth(),0);clip.close();
            c.save();c.clipPath(clip);h.design.draw(c,this);c.restore();
        }
    }
}
