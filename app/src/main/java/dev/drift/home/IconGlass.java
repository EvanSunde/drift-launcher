package dev.drift.home;
import android.graphics.*;

/** Shared by all instances of an app at the same size. Gradients replace per-frame blur. */
final class IconGlass {
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF inner=new RectF(),outer=new RectF();
    Shader halo,body,rim;
    int color,accent;
    float radius;
    boolean themed;
    IconGlass(int color,int accent,boolean themed){
        this.color=color;this.accent=accent;this.themed=themed;
    }
    void size(Rect b){
        float s=Math.min(b.width(),b.height());
        if(s<=0)return;
        float x=b.exactCenterX(),y=b.exactCenterY();
        if(outer.width()==s&&outer.centerX()==x&&outer.centerY()==y)return;
        outer.set(x-s/2,y-s/2,x+s/2,y+s/2);inner.set(outer);
        inner.inset(s*.086f,s*.086f);radius=s*.265f;
        halo=new RadialGradient(x,y,s*.5f,new int[]{Glass.alpha(color,0),Glass.alpha(color,65),
            Glass.alpha(color,204),Glass.alpha(color,0)},new float[]{0,.48f,.80f,1},Shader.TileMode.CLAMP);
        int shade=Glass.mix(accent,0xff13162a,.63f);
        body=new LinearGradient(inner.left,inner.top,inner.right,inner.bottom,
            themed?new int[]{Glass.alpha(Glass.mix(color,Color.WHITE,.5f),247),Glass.alpha(accent,240),
                Glass.alpha(Glass.mix(Glass.mix(accent,color,.48f),shade,.38f),210)}:
                new int[]{Glass.alpha(Glass.mix(color,Color.WHITE,.4f),170),Glass.alpha(shade,200),Glass.alpha(color,174)},
            new float[]{0,.47f,1},Shader.TileMode.CLAMP);
        rim=new LinearGradient(inner.left,inner.top,inner.right,inner.bottom,
            new int[]{0xf0ffffff,Glass.alpha(color,205),0x4cffffff,Glass.alpha(color,240)},null,Shader.TileMode.CLAMP);
    }
    void draw(Canvas c){
        paint.setStyle(Paint.Style.FILL);paint.setShader(halo);c.drawRect(outer,paint);
        paint.setShader(body);c.drawRoundRect(inner,radius,radius,paint);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Math.max(1,outer.width()*.022f));
        paint.setShader(rim);c.drawRoundRect(inner,radius,radius,paint);
    }
}
