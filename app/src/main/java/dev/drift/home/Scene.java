package dev.drift.home;

import android.content.Context;
import android.graphics.*;
import android.net.Uri;
import java.util.Random;

final class Scene {
    final Bitmap image, mist;
    final Ridge ridge;
    final String id;
    final int accent, ink;
    final boolean failed;
    static final int[][] colors={
        {0xff25264c,0xffae5c73,0xffffb478,0xffffe5ac,0xff975061,0xff301932},
        {0xff0c2844,0xff267981,0xff99dbbb,0xffffedc4,0xff326977,0xff071e34},
        {0xff21194b,0xff7856b0,0xffffacc3,0xffffdfde,0xff704785,0xff171136}
    };
    Scene(Context c,String key,int w,int h){
        id=key;
        float scale=Math.min(1,Math.min(1080f/w,2400f/h));
        w=Math.max(8,Math.round(w*scale)); h=Math.max(8,Math.round(h*scale));
        Bitmap b=null;
        int index=Library.art.indexOf(key);
        if(index<0){
            final int width=w,height=h;
            try{
                ImageDecoder.Source source=ImageDecoder.createSource(c.getContentResolver(),Uri.parse(key));
                Bitmap input=ImageDecoder.decodeBitmap(source,(decoder,info,s)->{
                    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                    int x=info.getSize().getWidth(), y=info.getSize().getHeight();
                    float ratio=Math.min(1f,Math.min(3200f/Math.max(x,y),Math.max(width/(float)x,height/(float)y)));
                    decoder.setTargetSize(Math.max(1,Math.round(x*ratio)),Math.max(1,Math.round(y*ratio)));
                });
                b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
                cover(new Canvas(b),input,255);
                input.recycle();
            } catch(Exception e){ b=null; }
        }
        failed=index<0 && b==null;
        image=b==null?landscape(Math.max(0,index),w,h):b;
        ridge=new Ridge(image);
        mist=Bitmap.createScaledBitmap(image,9,Math.max(8,9*h/w),true);
        float best=-1; int chosen=0;
        float[] hsv=new float[3];
        for(int y=0;y<mist.getHeight();y++) for(int x=0;x<9;x++){
            int pixel=mist.getPixel(x,y);
            Color.colorToHSV(pixel,hsv);
            float rank=hsv[1]*hsv[2]*(1-Math.abs(.7f-hsv[2]));
            if(rank>best){ best=rank; chosen=pixel; }
        }
        Color.colorToHSV(chosen,hsv);
        hsv[1]=Math.min(.44f,hsv[1]*.65f);
        hsv[2]=1;
        accent=index>=0?colors[index][2]:Color.HSVToColor(hsv);
        ink=Color.rgb(9+Color.red(accent)/14,11+Color.green(accent)/14,16+Color.blue(accent)/14);
    }
    static void cover(Canvas c,Bitmap b,int alpha){
        int w=c.getWidth(),h=c.getHeight();
        float s=Math.max(w/(float)b.getWidth(),h/(float)b.getHeight());
        float dx=(w-b.getWidth()*s)/2,dy=(h-b.getHeight()*s)/2;
        Paint p=new Paint(Paint.FILTER_BITMAP_FLAG); p.setAlpha(alpha);
        c.drawBitmap(b,null,new RectF(dx,dy,w-dx,h-dy),p);
    }
    static Bitmap landscape(int index,int w,int h){
        int[] k=colors[index];
        Random r=new Random(45+index);
        Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0,0,0,h*.62f,new int[]{k[0],k[1],k[2],k[3]},new float[]{0,.58f,.9f,1},Shader.TileMode.CLAMP));
        c.drawPaint(p); p.setShader(null);
        for(int i=0;i<130;i++){
            p.setColor(0x75fff7e1); c.drawCircle(r.nextFloat()*w,r.nextFloat()*h*.37f,w*r.nextFloat()*.0019f,p);
        }
        float x=w*(index==1?.33f:.68f), y=h*.466f;
        p.setShader(new RadialGradient(x,y,w*.42f,0x88ffd797,0x00ffdd99,Shader.TileMode.CLAMP));
        c.drawPaint(p); p.setShader(null); p.setColor(k[3]); c.drawCircle(x,y,w*.115f,p);
        for(int n=0;n<9;n++){
            Path path=new Path(); path.moveTo(0,h);
            double phase=r.nextDouble()*7;
            float grain=0;
            for(int i=0;i<=w;i++){
                double u=i/(double)w;
                grain=grain*.965f+(r.nextFloat()-.5f)*.003f;
                double ridge=.521+n*.043+.052*Math.sin(4*u+phase)+.021*Math.sin(11*u+phase)+.009*Math.cos(22*u+n)+grain;
                path.lineTo(i,(float)(h*ridge));
            }
            path.lineTo(w,h);path.close();
            int tint=k[4];
            int top=(int)new android.animation.ArgbEvaluator().evaluate(n/8f,tint,k[5]);
            p.setShader(new LinearGradient(0,h*(.44f+n*.043f),0,h*(.67f+n*.043f),top,n<6?k[2]:k[5],Shader.TileMode.CLAMP));
            c.drawPath(path,p);
        }
        return b;
    }
}
