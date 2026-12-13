package dev.drift.home;

import android.view.*;
import android.widget.FrameLayout;
import android.graphics.*;

/** Own the vertical drag only once it wins against taps and list scrolling. */
final class MotionRoot extends FrameLayout {
    final Home h;
    final int slop;
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path surface=new Path();
    float startX,startY,initial,focusX;
    boolean eligible,dragging;
    Apps.Entry cover;
    VelocityTracker tracker;
    MotionRoot(Home home){
        super(home);h=home;slop=ViewConfiguration.get(h).getScaledTouchSlop();
    }
    boolean over(View v,MotionEvent e){
        Rect rect=new Rect();
        return v.getGlobalVisibleRect(rect) && rect.contains((int)e.getRawX(),(int)e.getRawY());
    }
    public boolean onInterceptTouchEvent(MotionEvent e){
        float dy=e.getY()-startY;
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                initial=h.progress;startX=e.getX();startY=e.getY();dragging=false;
                cover=initial==0?h.apps.coverAt(e):null;
                eligible=initial<1?!over(h.widgets.slot,e): (!over(h.apps.bar,e) && !over(h.apps.index,e)
                    && (!over(h.apps.grid,e)||!h.apps.grid.canScrollVertically(-1)));
                if(tracker!=null)tracker.recycle();
                tracker=VelocityTracker.obtain();tracker.addMovement(e);
                if(initial>0&&initial<1 && h.slide!=null&&h.slide.isRunning()){
                    h.slide.cancel();dragging=true;return true;
                }
                break;
            case MotionEvent.ACTION_MOVE:
                if(!eligible||e.getPointerCount()!=1)break;
                if(tracker!=null)tracker.addMovement(e);
                if(Math.abs(dy)>slop && Math.abs(dy)>Math.abs(e.getX()-startX)){
                    if((initial==1&&dy<0)||(initial==0&&dy>0)){
                        eligible=false;break;
                    }
                    dragging=true;
                    if(h.slide!=null)h.slide.cancel();
                    return true;
                }
                break;
        }
        return false;
    }
    public boolean onTouchEvent(MotionEvent e){
        if(!dragging||tracker==null)return super.onTouchEvent(e);
        tracker.addMovement(e);
        float travel=Math.max(1,getHeight()*.66f);
        focusX=e.getX();
        int action=e.getActionMasked();
        if(cover!=null){
            float distance=Math.max(0,startY-e.getY());
            h.dock.setTranslationY(-Math.min(h.dp(18),distance*.25f));
            if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
                h.dock.animate().translationY(0).setDuration(170).start();
                if(action==MotionEvent.ACTION_UP&&distance>h.dp(34)){
                    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);h.apps.folder(cover);
                }
                dragging=false;cover=null;tracker.recycle();tracker=null;
            }
            return true;
        }
        if(action==MotionEvent.ACTION_MOVE)h.position(initial+(startY-e.getY())/travel);
        if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
            tracker.computeCurrentVelocity(1000);
            float speed=-tracker.getYVelocity()/travel;
            boolean cancelled=action==MotionEvent.ACTION_CANCEL;
            boolean open=cancelled?initial>.5f:target(h.progress,speed);
            dragging=false;tracker.recycle();tracker=null;
            h.release(open,false,cancelled?0:speed);
        }
        return true;
    }
    static boolean target(float progress,float speed){
        return progress+Math.max(-.55f,Math.min(.55f,speed*.14f))>.5f;
    }
    // Critically damped response with initial velocity in screen-travels per second.
    static float spring(float from,float end,float speed,float seconds){
        float k=19f,delta=from-end;
        return end+(delta+(speed+k*delta)*seconds)*(float)Math.exp(-k*seconds);
    }
    protected boolean drawChild(Canvas c,View child,long time){
        if(child==h.drawer && h.progress>0){
            float p=h.progress,w=getWidth(),height=getHeight(),arc=4*p*(1-p);
            float edge=height*(1-p),r=h.dp(38)*arc;
            float x=Math.max(w*.2f,Math.min(w*.8f,focusX));
            float lift=h.dp(62)*arc;
            surface.rewind();surface.moveTo(0,height);surface.lineTo(0,edge+r);
            surface.quadTo(0,edge,r,edge);
            surface.cubicTo(x*.58f,edge,x*.64f,edge-lift,x,edge-lift);
            surface.cubicTo(x+(w-x)*.36f,edge-lift,x+(w-x)*.42f,edge,w-r,edge);
            surface.quadTo(w,edge,w,edge+r);surface.lineTo(w,height);surface.close();
            paint.setColor((h.ink&0xffffff)|0xb9000000);c.drawPath(surface,paint);
            if(arc>.025f){
                paint.setColor(h.accent);paint.setAlpha((int)(96*arc));paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(h.dp(1));c.drawPath(surface,paint);paint.setStyle(Paint.Style.FILL);
            }
        }
        return super.drawChild(c,child,time);
    }
}
