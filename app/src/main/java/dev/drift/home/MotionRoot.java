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
    int from=-1,to=-1;
    boolean reorder;
    int dockIndex(float x){
        int count=h.dock.getChildCount();
        float local=x-h.base.getLeft()-h.dock.getLeft();
        return Math.max(0,Math.min(count-1,(int)(local*count/Math.max(1,h.dock.getWidth()))));
    }
    VelocityTracker tracker;
    MotionRoot(Home home){
        super(home);h=home;slop=ViewConfiguration.get(h).getScaledTouchSlop();
    }
    boolean over(View v,MotionEvent e){
        Rect rect=new Rect();
        return v.getGlobalVisibleRect(rect) && rect.contains((int)e.getRawX(),(int)e.getRawY());
    }
    Glide.Menu menu;
    boolean menuCancelled;
    void follow(Studio.Sheet sheet){
        menu=new Glide.Menu(sheet,h);menuCancelled=false;
    }
    float pinchSpan;
    int originalSize;
    String resizing;
    boolean clockStart;
    float span(MotionEvent e){
        return (float)Math.hypot(e.getX(1)-e.getX(0),e.getY(1)-e.getY(0));
    }
    public boolean dispatchTouchEvent(MotionEvent e){
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN)menu=null;
        if(menu!=null){
            if(!menuCancelled){
                menuCancelled=true;
                MotionEvent stop=MotionEvent.obtain(e);stop.setAction(MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(stop);stop.recycle();
            }
            menu.move(e);return true;
        }
        if(action==MotionEvent.ACTION_DOWN)clockStart=h.progress==0&&over(h.clock,e);
        if(action==MotionEvent.ACTION_POINTER_DOWN&&clockStart&&!dragging&&e.getPointerCount()==2
                &&resizing==null&&h.current!=null&&span(e)>slop){
            MotionEvent cancel=MotionEvent.obtain(e);
            cancel.setAction(MotionEvent.ACTION_CANCEL);
            super.dispatchTouchEvent(cancel);cancel.recycle();
            originalSize=h.design.size;pinchSpan=span(e);resizing=h.current;
            h.clock.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            return true;
        }
        if(resizing!=null){
            boolean same=resizing.equals(h.current);
            if(same&&action==MotionEvent.ACTION_MOVE&&e.getPointerCount()==2){
                h.design.preview=Math.max(45,Math.min(160,Math.round(originalSize*span(e)/pinchSpan)));
                h.placeTime();
            }
            if(!same||action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_UP
                    ||action==MotionEvent.ACTION_POINTER_UP){
                int next=h.design.preview;h.design.preview=0;resizing=null;clockStart=false;
                if(same&&action!=MotionEvent.ACTION_CANCEL&&next>0)h.design.set("size",next);
                else h.placeTime();
            }
            return true;
        }
        return super.dispatchTouchEvent(e);
    }
    public boolean onInterceptTouchEvent(MotionEvent e){
        float dy=e.getY()-startY;
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                initial=h.progress;startX=e.getX();startY=e.getY();dragging=false;
                reorder=false;
                from=initial==0 && over(h.dock,e)&&h.dock.getChildCount()>1?dockIndex(startX):-1;
                to=from;
                cover=initial==0?h.apps.coverAt(e):null;
                eligible=initial<1?true: (!over(h.apps.navigation,e) && !over(h.apps.index,e)
                    && (!over(h.apps.currentGrid(),e)||!h.apps.currentGrid().canScrollVertically(-1)));
                if(tracker!=null)tracker.recycle();
                tracker=VelocityTracker.obtain();tracker.addMovement(e);
                if(initial>0&&initial<1 && h.slide!=null&&h.slide.isRunning()){
                    h.slide.cancel();dragging=true;return true;
                }
                break;
            case MotionEvent.ACTION_MOVE:
                if(!eligible||e.getPointerCount()!=1)break;
                if(tracker!=null)tracker.addMovement(e);
                float dx=e.getX()-startX;
                if(from>=0 && Math.abs(dx)>slop*2 && Math.abs(dx)>1.6f*Math.abs(dy)){
                    reorder=true;dragging=true;cover=null;return true;
                }
                if(Math.abs(dy)>slop && Math.abs(dy)>Math.abs(e.getX()-startX)){
                    if((initial==1&&dy<0)||(initial==0&&dy>0))break;
                    if(initial==0 && over(h.widgets.slot,e) && Math.abs(dy)<h.dp(32))break;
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
        float travel=Math.max(1,Math.min(h.dp(360),getHeight()*.5f));
        focusX=e.getX();
        int action=e.getActionMasked();
        if(reorder){
            int target=dockIndex(e.getX());
            if(target!=to){to=target;performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);}
            int width=h.dock.getWidth()/Math.max(1,h.dock.getChildCount());
            boolean done=action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL;
            for(int i=0;i<h.dock.getChildCount();i++){
                View item=h.dock.getChildAt(i);
                if(i==from){
                    item.setTranslationX(done?0:Math.max(-from*width,Math.min((h.dock.getChildCount()-1-from)*width,e.getX()-startX)));
                    item.setTranslationY(done?0:-h.dp(9));item.setTranslationZ(done?0:h.dp(6));
                }else{
                    float offset=i>from&&i<=to?-width:i<from&&i>=to?width:0;
                    if(done||item.getTranslationX()!=offset)item.animate().translationX(done?0:offset).setDuration(100).start();
                }
            }
            if(done){
                if(action==MotionEvent.ACTION_UP)h.apps.reorder(from,to);
                dragging=reorder=false;tracker.recycle();tracker=null;
            }
            return true;
        }
        if(cover!=null && startY-e.getY()>h.dp(114)){
            cover=null;h.dock.setTranslationY(0);
        }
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
        if(action==MotionEvent.ACTION_MOVE||action==MotionEvent.ACTION_UP)
            h.position(initial+(startY-e.getY())/travel);
        if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
            tracker.computeCurrentVelocity(1000);
            float speed=-tracker.getYVelocity()/travel;
            boolean cancelled=action==MotionEvent.ACTION_CANCEL;
            boolean open=cancelled?initial>.5f:target(h.progress,speed);
            if(!cancelled && initial<.5f && startY-e.getY()>=h.dp(72) && speed>-.6f)open=true;
            if(!cancelled && initial>.5f && e.getY()-startY>=h.dp(96) && speed<.6f)open=false;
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
            float x=focusX<=0?w*.5f:Math.max(w*.29f,Math.min(w*.71f,focusX));
            float lift=h.dp(40)*arc;
            surface.rewind();surface.moveTo(0,height);surface.lineTo(0,edge+r);
            surface.quadTo(0,edge,r,edge);
            surface.cubicTo(r+(x-r)*.45f,edge,x-(x-r)*.39f,edge-lift,x,edge-lift);
            surface.cubicTo(x+(w-r-x)*.39f,edge-lift,w-r-(w-r-x)*.45f,edge,w-r,edge);
            surface.quadTo(w,edge,w,edge+r);surface.lineTo(w,height);surface.close();
            paint.setColor((h.ink&0xffffff)|0x99000000);c.drawPath(surface,paint);
            if(arc>.025f){
                paint.setColor(h.accent);paint.setAlpha((int)(96*arc));paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(h.dp(1));c.drawPath(surface,paint);paint.setStyle(Paint.Style.FILL);
            }
        }
        return super.drawChild(c,child,time);
    }
}
