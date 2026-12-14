package dev.drift.home;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Frosted glass derived from local palette stops without stretching a photo into a button. */
final class Glass extends Drawable {
    final Home home;
    int tint;
    final float radius;
    final boolean light;
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF frame=new RectF();
    Shader glow,rim,body;
    int opacity=255;
    Glass(Home h,int accent,int dp,boolean light){
        home=h;tint=accent;radius=h.dp(dp);this.light=light;
    }
    static int alpha(int c,int a){return (c&0xffffff)|(a<<24);}
    static int mix(int a,int b,float t){
        return Color.rgb(Math.round(Color.red(a)*(1-t)+Color.red(b)*t),Math.round(Color.green(a)*(1-t)+Color.green(b)*t),Math.round(Color.blue(a)*(1-t)+Color.blue(b)*t));
    }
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
    void tint(int next){
        if(tint==next)return;
        tint=next;onBoundsChange(getBounds());invalidateSelf();
    }
    protected void onBoundsChange(Rect b){
        if(b.isEmpty())return;
        frame.set(b);frame.inset(1,1);
        int base=mix(home.ink,tint,light?.18f:.105f);
        body=new LinearGradient(0,0,0,b.height(),alpha(base,light?105:226),alpha(home.ink,light?95:238),Shader.TileMode.CLAMP);
        glow=new RadialGradient(frame.width()*.24f,0,Math.max(1,frame.width()*.73f),
            alpha(tint,light?70:42),alpha(tint,0),Shader.TileMode.CLAMP);
        rim=new LinearGradient(0,0,b.width()*.32f,b.height(),new int[]{0x77ffffff,0x23ffffff,alpha(tint,72)},null,Shader.TileMode.CLAMP);
    }
    public void draw(Canvas c){
        float r=Math.min(radius,Math.min(frame.width(),frame.height())/2);
        p.setStyle(Paint.Style.FILL);p.setAlpha(opacity);
        p.setShader(body);c.drawRoundRect(frame,r,r,p);
        p.setShader(glow);c.drawRoundRect(frame,r,r,p);
        p.setShader(rim);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(1,home.dp(1)*.65f));
        c.drawRoundRect(frame,r,r,p);
    }
    public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    public void setAlpha(int v){opacity=v;invalidateSelf();}
    public void setColorFilter(ColorFilter filter){p.setColorFilter(filter);invalidateSelf();}
}
