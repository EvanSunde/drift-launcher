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
    boolean dockDrag,pageDrag,canPage,shelfDrag,canShelf;
    float shelfStart;
    float pageOffset;
    int pageAtDown;
    static int section(int page,float offset,float speed,int width){
        float projected=offset+Math.max(-width*.43f,Math.min(width*.43f,speed*.115f));
        int step=Math.abs(projected)>width*.205f?(projected<0?1:-1):0;
        return Math.max(0,Math.min(2,page+step));
    }
    void page(MotionEvent e){
        int action=e.getActionMasked(),w=Math.max(1,h.apps.panel.getWidth());
        float dx=e.getX()-startX;
        boolean edge=pageAtDown==0&&dx>0||pageAtDown==2&&dx<0;
        pageOffset=dx/(1+Math.abs(dx)/w)*(edge?.15f:.53f);
        h.apps.panel.setTranslationX(pageOffset);
        h.apps.panel.setAlpha(1-.38f*Math.min(1,Math.abs(dx)/w));
        if(action!=MotionEvent.ACTION_UP&&action!=MotionEvent.ACTION_CANCEL)return;
        tracker.computeCurrentVelocity(1000);
        int next=action==MotionEvent.ACTION_CANCEL?pageAtDown:section(pageAtDown,dx,tracker.getXVelocity(),w);
        if(next!=pageAtDown){
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            h.apps.switchTab(new int[]{0,2,1}[next],-1,tracker.getXVelocity());
        }else if(h.prefs.getBoolean("calm",false)){h.apps.panel.setTranslationX(0);h.apps.panel.setAlpha(1);}
        else h.apps.panel.animate().translationX(0).alpha(1).setDuration(210)
            .setInterpolator(new android.view.animation.DecelerateInterpolator(2)).start();
        dragging=pageDrag=false;tracker.recycle();tracker=null;
    }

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
        return v!=null&&v.isShown() && v.getGlobalVisibleRect(rect) && rect.contains((int)e.getRawX(),(int)e.getRawY());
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
        if(action==MotionEvent.ACTION_DOWN)clockStart=h.progress==0&&h.shelf.progress==0&&over(h.clock,e);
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
                reorder=pageDrag=shelfDrag=false;
                shelfStart=h.shelf.progress;
                canShelf=initial==0&&(shelfStart>0?!over(h.shelf.strip,e):
                    !over(h.dock,e)&&!over(h.deck.counter,e)&&!over(h.deck.extra,e)&&!over(h.bottom,e)&&!over(h.widgets.slot,e)&&!over(h.deck.rail,e)&&!over(h.player.slot,e));
                dockDrag=initial==1&&over(h.apps.navigation,e);
                canPage=initial==1&&h.apps.bar.getVisibility()!=VISIBLE&&(dockDrag
                    ||startY<h.apps.panel.getTop()+h.drawer.getTop()||h.apps.categories.view.getVisibility()==VISIBLE);
                if(initial==1&&h.apps.index.scrubbing)h.apps.index.stopScrub();
                from=initial==0 && over(h.dock,e)&&h.dock.getChildCount()>1?dockIndex(startX):-1;
                to=from;
                cover=initial==0?h.apps.coverAt(e):null;
                eligible=initial<1||dockDrag||canPage||(!h.apps.index.scrolling&&!over(h.apps.index,e)
                    && (!over(h.apps.currentGrid(),e)||!h.apps.currentGrid().canScrollVertically(-1)));
                if(tracker!=null)tracker.recycle();
                tracker=VelocityTracker.obtain();tracker.addMovement(e);
                if(shelfStart>0&&shelfStart<1&&h.shelf.settle!=null&&h.shelf.settle.isRunning()){
                    h.shelf.settle.cancel();dragging=shelfDrag=true;return true;
                }
                if(initial>0&&initial<1 && h.slide!=null&&h.slide.isRunning()){
                    dockDrag=false;from=-1;cover=null;
                    h.slide.cancel();dragging=true;return true;
                }
                break;
            case MotionEvent.ACTION_MOVE:
                if(!eligible||e.getPointerCount()!=1)break;
                if(tracker!=null)tracker.addMovement(e);
                float dx=e.getX()-startX;
                if(canShelf&&Math.abs(dx)>slop*1.6f&&Math.abs(dx)>1.45f*Math.abs(dy)){
                    if(shelfStart==0){
                        if(dx<0&&startX<getWidth()*.5f)break;
                        h.shelf.direction=dx<0?-1:1;
                    }
                    if(h.shelf.settle!=null)h.shelf.settle.cancel();
                    dragging=shelfDrag=true;cover=null;return true;
                }
                if(shelfStart>0)break;
                if(canPage&&Math.abs(dx)>slop*1.3f&&Math.abs(dx)>1.3f*Math.abs(dy)){
                    pageDrag=dragging=true;pageAtDown=Apps.order(h.apps.tab);h.apps.panel.animate().cancel();return true;
                }
                if(from>=0 && Math.abs(dx)>slop*2 && Math.abs(dx)>1.6f*Math.abs(dy)){
                    reorder=true;dragging=true;cover=null;return true;
                }
                if(Math.abs(dy)>slop && Math.abs(dy)>Math.abs(e.getX()-startX)){
                    if(initial==1&&!dockDrag&&(dy<0||over(h.apps.currentGrid(),e)&&h.apps.currentGrid().canScrollVertically(-1)))break;
                    if(initial==0&&dy>0)break;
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
        if(shelfDrag){
            float width=Math.max(1,getWidth()*.84f),delta=(e.getX()-startX)*h.shelf.direction;
            if(action==MotionEvent.ACTION_MOVE||action==MotionEvent.ACTION_UP)h.shelf.position(shelfStart+delta/width);
            if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
                tracker.computeCurrentVelocity(1000);
                float velocity=tracker.getXVelocity()*h.shelf.direction/width;
                boolean cancelled=action==MotionEvent.ACTION_CANCEL;
                boolean open=cancelled?shelfStart>.5f:decide(shelfStart,h.shelf.progress,velocity,delta,width);
                h.shelf.release(open,cancelled?0:velocity);dragging=shelfDrag=false;
                tracker.recycle();tracker=null;
            }
            return true;
        }
        if(pageDrag){page(e);return true;}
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
            h.position(dockDrag?1-Math.abs(e.getY()-startY)/h.dp(168):initial+(startY-e.getY())/travel);
        if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
            tracker.computeCurrentVelocity(1000);
            float speed=-tracker.getYVelocity()/travel;
            if(dockDrag)speed=tracker.getYVelocity()*(e.getY()>=startY?-1:1)/h.dp(168);
            boolean cancelled=action==MotionEvent.ACTION_CANCEL;
            float distance=dockDrag?-Math.abs(startY-e.getY()):startY-e.getY();
            boolean open=cancelled?initial>.5f:decide(initial,h.progress,speed,distance,dockDrag?h.dp(168):travel);
            dragging=false;tracker.recycle();tracker=null;
            h.release(open,false,cancelled?0:speed);
        }
        return true;
    }
    static boolean decide(float initial,float position,float speed,float distance,float travel){
        // A brief movement needs momentum. A deliberate pull needs less travel than a half screen.
        if(initial>0&&initial<1)return target(position,speed);
        float direction=initial==0?1:-1;
        float fraction=distance*direction/Math.max(1,travel);
        float projected=fraction+Math.max(-.38f,Math.min(.38f,speed*direction*.12f));
        boolean commit=fraction>.045f&&projected>.215f;
        return initial==0?commit:!commit;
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
        if(child==h.base&&h.wake>0&&h.progress==0){
            c.save();float scale=1-.038f*h.wake;
            c.scale(scale,scale,getWidth()*.5f,getHeight()*.46f);
            c.translate(0,h.dp(14)*h.wake);
            boolean drawn=super.drawChild(c,child,time);c.restore();return drawn;
        }
        if(child==h.drawer && h.progress>0){
            float p=h.progress,w=getWidth(),height=getHeight(),arc=4*p*(1-p);
            float edge=height*(1-p),r=h.dp(38)*arc;
            float x=focusX<=0?w*.5f:Math.max(w*.29f,Math.min(w*.71f,focusX));
            float lift=h.dp(36)*arc;
            if(h.prefs.getBoolean("calm",false))lift=0;
            surface.rewind();surface.moveTo(0,height);surface.lineTo(0,edge+r);
            surface.quadTo(0,edge,r,edge);
            // Blend the touch wave with the silhouette of the photo at the top edge.
            float lastX=r,lastY=edge;
            for(int i=1;i<=24;i++){
                float t=i/24f,px=r+(w-2*r)*t;
                float d=(px-x)/(.34f*w),touch=1/(1+d*d*2.6f);
                float contour=h.plane.profile[i];
                float py=edge-lift*(float)Math.sin(Math.PI*t)*(.8f*touch+.72f*contour);
                surface.quadTo(lastX,lastY,(lastX+px)*.5f,(lastY+py)*.5f);
                lastX=px;lastY=py;
            }
            surface.lineTo(w-r,edge);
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
