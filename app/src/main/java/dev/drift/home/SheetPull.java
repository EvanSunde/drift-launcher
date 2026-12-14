package dev.drift.home;

import android.app.Dialog;
import android.view.*;

/** Drag only from a sheet's grip or heading. Its body keeps native scrolling and sliders. */
final class SheetPull implements View.OnTouchListener {
    final Home h;
    final Dialog dialog;
    final View sheet;
    final int slop;
    float origin,offset;
    VelocityTracker speed;
    boolean dragged;
    SheetPull(Home h,Dialog dialog,View sheet){
        this.h=h;this.dialog=dialog;this.sheet=sheet;
        slop=ViewConfiguration.get(h).getScaledTouchSlop();
    }
    @Override public boolean onTouch(View v,MotionEvent event){
        int action=event.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            if(speed!=null)speed.recycle();
            speed=VelocityTracker.obtain();origin=event.getRawY();dragged=false;
            offset=sheet.getTranslationY();
            v.getParent().requestDisallowInterceptTouchEvent(true);
        }
        if(speed==null)return false;
        MotionEvent screen=MotionEvent.obtain(event);
        screen.offsetLocation(event.getRawX()-event.getX(),event.getRawY()-event.getY());
        speed.addMovement(screen);screen.recycle();
        float dy=event.getRawY()-origin;
        if(!dragged&&Math.abs(dy)>slop){
            dragged=true;sheet.animate().cancel();sheet.setAlpha(1);sheet.setScaleX(1);sheet.setScaleY(1);
        }
        float y=Math.max(0,offset+dy);
        if(dragged&&action==MotionEvent.ACTION_MOVE)sheet.setTranslationY(y);
        if(action!=MotionEvent.ACTION_UP&&action!=MotionEvent.ACTION_CANCEL)return true;
        speed.computeCurrentVelocity(1000);
        float height=Math.max(h.dp(150),Math.min(sheet.getHeight(),h.dp(410)));
        float velocity=Math.max(-6,Math.min(6,speed.getYVelocity()/height));
        speed.recycle();speed=null;
        if(!dragged){if(action==MotionEvent.ACTION_UP&&v.isClickable())v.performClick();return true;}
        boolean close=action==MotionEvent.ACTION_UP&&MotionRoot.decide(0,0,velocity,y,height);
        int end=close?sheet.getHeight():0;
        if(h.prefs.getBoolean("calm",false)){sheet.setTranslationY(end);if(close)dialog.dismiss();return true;}
        float initial=velocity*height/(Math.abs(end-y)<1?1:end-y);
        float rate=Math.min(13,Math.max(-2,initial));
        sheet.animate().translationY(end).alpha(close?0:1).setDuration(close?240:310)
            .setInterpolator(t->t==1?1:MotionRoot.spring(0,1,rate,t*.34f))
            .withEndAction(()->{if(close&&dialog.isShowing())dialog.dismiss();}).start();
        return true;
    }
}
