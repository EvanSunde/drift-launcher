package dev.drift.home;

import android.graphics.*;
import android.view.*;
import android.widget.*;

/** One pointer owns one action. A vertical scroll can never become a launch. */
final class Glide extends GridView {
    final Apps apps;
    final Home home;
    final int slop;
    float x,y,downX,downY;
    boolean track,scroll,select;
    View hot;
    Apps.Entry choice;

    Glide(Apps a){
        super(a.h);apps=a;home=a.h;slop=ViewConfiguration.get(home).getScaledTouchSlop();
    }
    int landing=-1;
    // A GridView becoming visible after a data change can replace a selection with its
    // previously saved scroll position. Apply the requested row once those children exist.
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
        super.onLayout(changed,l,t,r,b);
        if(landing>=0){
            int row=landing;landing=-1;
            if(row<getCount()){setSelection(row);layoutChildren();}
        }
    }
    int at(float px,float py){
        int pos=pointToPosition((int)px,(int)py);
        if(pos>=0&&pos<apps.visible.size())return pos;
        return -1;
    }
    void lightUnderFinger(){
        if(apps.index.letters.isEmpty())return;
        int pos=at(x,y);
        if(pos>=0)apps.index.light(apps.index.letter(apps.visible.get(pos)));
    }
    void mark(View view){
        if(hot==view)return;
        if(hot!=null){
            hot.animate().cancel();hot.setScaleX(1);hot.setScaleY(1);hot.setTranslationZ(0);
            hot.setBackground(null);
        }
        hot=view;
        if(hot!=null){
            hot.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            hot.setTranslationZ(home.dp(5));
            hot.setBackground(new Glass(home,home.accent,21,true));
            if(!home.prefs.getBoolean("calm",false))hot.animate().scaleX(1.09f).scaleY(1.09f).setDuration(80).start();
        }
    }
    final Runnable edgeScroll=new Runnable(){
        public void run(){
            if(!select||!track||!isShown())return;
            int band=home.dp(44);
            int dir=y<band?-1:y>getHeight()-band?1:0;
            if(dir==0||y<0||y>=getHeight()||!canScrollVertically(dir))return;
            scrollListBy(home.dp(7)*dir);
            aim(x,y);
        }
    };
    void aim(float px,float py){
        removeCallbacks(edgeScroll);
        if(select&&track&&(py<home.dp(44)||py>getHeight()-home.dp(44)))postOnAnimation(edgeScroll);
        x=px;y=py;
        int pos=at(x,y);
        choice=pos>=0?apps.visible.get(pos):null;
        lightUnderFinger();
        mark(pos>=0?getChildAt(pos-getFirstVisiblePosition()):null);
    }
    void finish(boolean commit){
        removeCallbacks(edgeScroll);
        if(commit&&choice!=null)performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        Apps.Entry target=choice;
        mark(null);choice=null;track=scroll=select=false;
        getParent().requestDisallowInterceptTouchEvent(false);
        apps.index.light(null);
        if(commit&&target!=null&&apps.visible.contains(target))apps.launch(target);
    }
    public boolean onTouchEvent(MotionEvent e){
        int a=e.getActionMasked();
        if(a==MotionEvent.ACTION_DOWN){
            removeCallbacks(edgeScroll);
            downX=x=e.getX();downY=y=e.getY();scroll=apps.index.scrolling;
            track=true;select=false;apps.index.removeCallbacks(apps.index.hide);lightUnderFinger();
        }else if(a==MotionEvent.ACTION_CANCEL||a==MotionEvent.ACTION_POINTER_DOWN){
            finish(false);
            return super.onTouchEvent(e);
        }else if(track){
            x=e.getX();y=e.getY();
            if(a==MotionEvent.ACTION_MOVE&&!scroll&&!select){
                float dx=Math.abs(x-downX),dy=Math.abs(y-downY);
                if(dy>slop&&dy>=dx)scroll=true;
                else if(dx>slop*1.4f&&dx>dy&&home.prefs.getBoolean("glide",true)){
                    MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);
                    super.onTouchEvent(cancel);cancel.recycle();
                    getParent().requestDisallowInterceptTouchEvent(true);
                    select=true;
                }
            }
            if(select){
                aim(x,y);
                if(a==MotionEvent.ACTION_UP)finish(true);
                return true;
            }
            if(a==MotionEvent.ACTION_MOVE)lightUnderFinger();
            if(a==MotionEvent.ACTION_UP){
                track=false;
                if(!scroll)apps.index.light(null);
                else apps.index.postDelayed(apps.index.hide,240);
            }
        }
        return super.onTouchEvent(e);
    }
    // The menu is another window. The initial pointer stream still belongs to Home.
    static final class Menu {
        final Studio.Sheet sheet;
        final Home h;
        View hit;
        final int[] loc=new int[2];
        boolean dragged;
        Menu(Studio.Sheet s,Home home){sheet=s;h=home;}
        View target(View v,float x,float y){
            if(v.getVisibility()!=View.VISIBLE||!v.isEnabled())return null;
            v.getLocationOnScreen(loc);
            if(x<loc[0]||x>=loc[0]+v.getWidth()||y<loc[1]||y>=loc[1]+v.getHeight())return null;
            if(v instanceof ViewGroup){
                ViewGroup group=(ViewGroup)v;
                for(int i=group.getChildCount()-1;i>=0;i--){
                    View child=target(group.getChildAt(i),x,y);
                    if(child!=null)return child;
                }
            }
            return v.isClickable()?v:null;
        }
        void hover(View v){
            if(v==hit)return;
            if(hit!=null){hit.setForeground(null);hit.setScaleX(1);hit.setScaleY(1);}
            hit=v;
            if(v!=null){
                v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                v.setForeground(h.pill(Glass.alpha(sheet.tone,64),14));
                if(!h.prefs.getBoolean("calm",false)){v.setScaleX(.96f);v.setScaleY(.96f);}
            }
        }
        void move(MotionEvent e){
            int action=e.getActionMasked();
            MotionRoot root=(MotionRoot)h.root;
            if(!sheet.dialog.isShowing()||action==MotionEvent.ACTION_CANCEL||e.getPointerCount()!=1){
                hover(null);root.menu=null;return;
            }
            if(Math.hypot(e.getX()-root.startX,e.getY()-root.startY)>h.dp(12))dragged=true;
            if(dragged){
                sheet.body.animate().cancel();sheet.body.setScaleX(1);sheet.body.setScaleY(1);sheet.body.setAlpha(1);
                hover(target(sheet.body,e.getRawX(),e.getRawY()));
            }
            if(action==MotionEvent.ACTION_UP){
                View selected=hit;hover(null);root.menu=null;
                if(selected!=null)selected.performClick();
                else if(dragged)sheet.dialog.dismiss();
            }
        }
    }
}
