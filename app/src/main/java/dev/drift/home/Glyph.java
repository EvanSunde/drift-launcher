package dev.drift.home;

import android.graphics.*;
import android.view.View;

/** Monoline icons in a shared 24-unit grid. */
final class Glyph extends View {
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    final String kind;
    final Path path=new Path();
    Glyph(Home h,String kind,int color){
        super(h);this.kind=kind;
        p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.75f);
        p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
    }
    void line(Canvas c,float... pts){
        path.rewind();path.moveTo(pts[0],pts[1]);
        for(int i=2;i<pts.length;i+=2)path.lineTo(pts[i],pts[i+1]);
        c.drawPath(path,p);
    }
    protected void onDraw(Canvas c){
        float s=Math.min(getWidth(),getHeight())/24f;
        c.translate((getWidth()-24*s)/2,(getHeight()-24*s)/2);c.scale(s,s);
        switch(kind){
            case "calendar":c.drawRoundRect(3,5,21,21,3,3,p);line(c,8,3,8,7);line(c,16,3,16,7);line(c,4,10,20,10);break;
            case "stack":line(c,2,7,12,2,22,7,12,12,2,7);line(c,2,12,12,17,22,12);line(c,2,17,12,22,22,17);break;
            case "scan":line(c,3,8,3,3,8,3);line(c,16,3,21,3,21,8);line(c,21,16,21,21,16,21);line(c,8,21,3,21,3,16);line(c,6,12,18,12);break;
            case "shuffle":line(c,2,6,6,6,17,18,22,18);line(c,18,14,22,18,18,22);line(c,2,18,6,18,9,15);line(c,14,9,17,6,22,6);line(c,18,2,22,6,18,10);break;
            case "plus":line(c,4,12,20,12);line(c,12,4,12,20);break;
            case "gesture":line(c,4,16,12,8,20,16);line(c,7,9,12,4,17,9);break;
            case "spark":line(c,10,3,12,10,19,12,12,14,10,21,8,14,1,12,8,10,10,3);line(c,19,2,19,8);line(c,16,5,22,5);break;
            case "reply":line(c,10,5,3,12,10,19,10,15);path.rewind();path.moveTo(10,15);path.quadTo(18,14,21,20);path.quadTo(22,8,10,9);path.lineTo(10,5);c.drawPath(path,p);break;
            case "right":line(c,9,6,15,12,9,18);break;
            case "next":line(c,5,12,19,12);line(c,13,6,19,12,13,18);break;
            case "check":line(c,4,13,10,19,21,5);break;
            case "play":line(c,6,4,19,12,6,20,6,4);break;
            case "pause":p.setStrokeWidth(3);line(c,8,5,8,19);line(c,16,5,16,19);break;
            case "prev":line(c,5,5,5,19);line(c,18,5,8,12,18,19,18,5);break;
            case "skip":line(c,19,5,19,19);line(c,6,5,16,12,6,19,6,5);break;
            case "note":
                c.drawRoundRect(4,3,20,21,3,3,p);line(c,8,8,16,8);line(c,8,12,16,12);line(c,8,16,13,16);break;
            case "photos":
                c.drawRoundRect(2,3,22,21,4,4,p);c.drawCircle(8,9,1.6f,p);
                line(c,3,18,9,13,12,16,17,10,22,15);break;
            case "folder":
                line(c,2,8,2,5,9,5,12,8,22,8,22,20,2,20,2,8,12,8);break;
            case "clock":
                c.drawCircle(12,12,9,p);line(c,12,6,12,12,16,14);break;
            case "cycle":
                c.drawArc(3,3,21,21,25,132,false,p);c.drawArc(3,3,21,21,205,132,false,p);
                line(c,3,9,3,4,8,4);line(c,21,15,21,20,16,20);break;
            case "home":line(c,2,11,12,3,22,11,20,11,20,21,14,21,14,15,10,15,10,21,4,21,4,11,2,11);break;
            case "info":c.drawCircle(12,12,9,p);line(c,12,11,12,17);c.drawCircle(12,7,.45f,p);break;
            case "pin":line(c,6,3,18,3,16,5,16,10,20,15,4,15,8,10,8,5,6,3);line(c,12,15,12,22);break;
            case "remove":line(c,5,12,19,12);break;
            case "first":line(c,4,5,4,19);line(c,13,6,7,12,13,18);line(c,7,12,21,12);break;
            case "colors":c.drawCircle(9,9,6,p);c.drawCircle(15,9,6,p);c.drawCircle(12,15,6,p);break;
            case "grid":for(int x=3;x<20;x+=11)for(int y=3;y<20;y+=11)c.drawRoundRect(x,y,x+7,y+7,2,2,p);break;
            case "settings":for(int i=0;i<3;i++){
                int y=5+i*7,x=i==1?16:8;
                line(c,3,y,x-2,y);line(c,x+2,y,21,y);c.drawCircle(x,y,2,p);
            }break;
            case "search":c.drawCircle(10,10,7,p);line(c,15,15,21,21);break;
            case "close":line(c,6,6,18,18);line(c,18,6,6,18);break;
            case "down":line(c,5,9,12,16,19,9);break;
        }
    }
}
