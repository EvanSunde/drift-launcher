package dev.drift.home;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Reuse the already softened wallpaper. No live screen capture or blur passes. */
final class Glass extends Drawable {
    final Home home;
    final int tint;
    final float radius;
    final boolean light;
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    final Path cut=new Path();
    final RectF frame=new RectF();
    Shader glow,rim;
    Glass(Home h,int accent,int dp,boolean light){
        home=h;tint=accent;radius=h.dp(dp);this.light=light;
    }
    static int alpha(int c,int opacity){return (c&0xffffff)|(opacity<<24);}
    static int sample(Bitmap icon,int fallback){
        if(icon==null)return fallback;
        int best=0,color=fallback;
        for(int x=0;x<icon.getWidth();x+=4)for(int y=0;y<icon.getHeight();y+=4){
            int c=icon.getPixel(x,y);
            int r=Color.red(c),g=Color.green(c),b=Color.blue(c);
            int score=Math.max(r,Math.max(g,b))-Math.min(r,Math.min(g,b));
            if(Color.alpha(c)>190&&score>best&&score>46){
                best=score;color=Color.rgb(124+r/2,124+g/2,124+b/2);
            }
        }
        return color;
    }
    protected void onBoundsChange(Rect b){
        frame.set(b);frame.inset(1,1);
        cut.rewind();cut.addRoundRect(frame,radius,radius,Path.Direction.CW);
        glow=new RadialGradient(frame.left+frame.width()*.18f,frame.top,Math.max(1,frame.width()*.89f),
            alpha(tint,light?83:51),alpha(tint,0),Shader.TileMode.CLAMP);
        rim=new LinearGradient(0,0,b.width(),Math.max(1,b.height()),0x78ffffff,0x12ffffff,Shader.TileMode.CLAMP);
    }
    public void draw(Canvas c){
        c.save();c.clipPath(cut);p.setStyle(Paint.Style.FILL);p.setShader(null);
        p.setColor(alpha(home.ink,light?98:231));c.drawRect(frame,p);
        Scene sc=home.sky.shown;
        if(sc!=null){p.setAlpha(light?39:38);c.drawBitmap(sc.mist,null,frame,p);}
        p.setAlpha(255);p.setShader(glow);c.drawRect(frame,p);
        p.setShader(rim);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(home.dp(1));c.drawPath(cut,p);
        c.restore();
    }
    public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    public void setAlpha(int v){ }
    public void setColorFilter(ColorFilter filter){ }
}
