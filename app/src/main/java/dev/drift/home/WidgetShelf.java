package dev.drift.home;

import android.animation.*;
import android.app.AlarmManager;
import android.graphics.*;
import android.os.BatteryManager;
import android.view.*;
import android.widget.*;
import java.util.*;

/** A lateral layer over the same wallpaper. Each widget ID has only one live host view. */
final class WidgetShelf extends LinearLayout {
    final Home h;
    final ScrollView scroll;
    final LinearLayout body;
    FlowStrip strip;
    float progress;
    int direction=1;
    ValueAnimator settle;
    boolean built;
    WidgetShelf(Home home){
        super(home);h=home;
        setOrientation(VERTICAL);setClickable(true);setVisibility(INVISIBLE);
        scroll=new ScrollView(h);scroll.setVerticalScrollBarEnabled(false);
        body=h.stack(false);scroll.addView(body,-1,-2);
        addView(scroll,new LayoutParams(-1,0,1));
        h.root.addView(this,-1,-1);
    }
    TextView text(String content,int size,int color){
        TextView label=h.label(content,size);label.setTextColor(color);
        label.setPadding(h.dp(8),0,h.dp(8),0);label.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        label.setShadowLayer(h.dp(5),0,1,0xa0000000);
        return label;
    }
    void build(){
        built=true;body.removeAllViews();strip=null;
        if(getChildCount()>1)removeViewAt(1);
        setBackgroundColor(Glass.alpha(h.ink,154));
        LinearLayout heading=h.stack(true);
        TextView title=text("Widgets",32,Color.WHITE);title.setLetterSpacing(-.04f);
        heading.addView(title,new LayoutParams(0,-1,1));
        heading.addView(h.apps.button(new Glyph(h,"settings",h.accent),"Manage widgets",h.widgets::edit),h.dp(48),h.dp(48));
        heading.addView(h.apps.button(new Glyph(h,"plus",Color.WHITE),"Add a widget",h.widgets::add),h.dp(48),h.dp(48));
        body.addView(heading,-1,h.dp(74));
        LinearLayout glance=h.stack(true);
        int charge=h.getSystemService(BatteryManager.class).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        if(charge>=0&&charge<=100)glance.addView(readout("Battery",charge+"%",()->h.open(new android.content.Intent(android.provider.Settings.ACTION_BATTERY_SAVER_SETTINGS))),new LayoutParams(0,-1,1));
        AlarmManager.AlarmClockInfo alarm=h.getSystemService(AlarmManager.class).getNextAlarmClock();
        String time=alarm==null?"Set alarm":android.text.format.DateFormat.getTimeFormat(h).format(new Date(alarm.getTriggerTime()));
        glance.addView(readout("Next alarm",time,()->h.open(new android.content.Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS))),new LayoutParams(0,-1,1));
        body.addView(glance,-1,h.dp(102));
        List<ContextDeck.Pick> picks=h.deck.picks(false);
        if(!picks.isEmpty()){
            body.addView(text("Suggested",14,h.accent),-1,h.dp(40));
            strip=new FlowStrip(h,picks,false);body.addView(strip,-1,h.dp(74));
        }
        LinearLayout notes=h.stack(true);
        notes.setPadding(h.dp(15),0,h.dp(15),0);
        notes.addView(new Glyph(h,"note",h.accent),h.dp(23),h.dp(23));
        boolean draft=!h.prefs.getString("note","").trim().isEmpty();
        notes.addView(text(draft?"Continue note":"Write a note",17,Color.WHITE),new LayoutParams(0,-1,1));
        notes.addView(new Glyph(h,"next",h.accent),h.dp(20),h.dp(20));
        h.press(notes,h.studio::scratchpad);body.addView(notes,-1,h.dp(72));
        if(h.widgets.ids.isEmpty()){
            LinearLayout add=h.stack(false);add.setBackground(h.pill(Glass.alpha(h.accent,26),28));
            add.addView(new Glyph(h,"plus",h.accent),h.dp(26),h.dp(26));
            add.addView(h.label("Add an app widget",16),-1,h.dp(40));
            h.press(add,h.widgets::add);body.addView(add,-1,h.dp(126));
        }
        for(int id:h.widgets.ids){
            body.addView(new Space(h),1,h.dp(14));
            View v=h.widgets.obtain(id);
            body.addView(v,-1,h.dp(h.widgets.height(id)));
        }
        LinearLayout bar=h.stack(true);bar.setBackground(new Glass(h,h.accent,30,false));
        bar.addView(h.apps.button(new Glyph(h,"shuffle",h.accent),"Shuffle wallpaper",()->h.move(2)),h.dp(60),-1);
        TextView close=h.label("Home",16);h.press(close,()->release(false,0));
        bar.addView(close,new LayoutParams(0,-1,1));
        bar.addView(h.apps.button(new Glyph(h,"stack",h.accent),"Stack settings",h.deck::settings),h.dp(60),-1);
        addView(bar,-1,h.dp(56));
    }
    View readout(String label,String value,Runnable action){
        LinearLayout cell=h.stack(false);
        cell.addView(text(label,13,h.accent),-1,h.dp(25));
        TextView big=text(value,26,Color.WHITE);big.setMaxLines(1);
        big.setAutoSizeTextTypeUniformWithConfiguration(15,26,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        cell.addView(big,-1,h.dp(44));h.press(cell,action);return cell;
    }
    void position(float p){
        progress=Math.max(0,Math.min(1,p));
        if(progress>0&&!built)build();
        setVisibility(progress==0?INVISIBLE:VISIBLE);
        float width=h.root.getWidth();
        setTranslationX(-direction*width*(1-progress));setAlpha(Math.min(1,progress*2));
        h.base.setTranslationX(direction*progress*width*.3f);h.base.setAlpha(1-progress);
        h.base.setVisibility(progress==1?INVISIBLE:VISIBLE);
        h.sky.invalidate();
    }
    void finish(){
        if(settle!=null)settle.cancel();
        position(0);
        if(built){
            built=false;body.removeAllViews();strip=null;scroll.scrollTo(0,0);
            if(!h.widgets.ids.isEmpty())h.widgets.render();
        }
    }
    void release(boolean open,float speed){
        if(settle!=null)settle.cancel();
        float start=progress,end=open?1:0;
        if(h.prefs.getBoolean("calm",false)||start==end){if(open)position(1);else finish();return;}
        settle=ValueAnimator.ofFloat(0,1);settle.setDuration(410);
        settle.setInterpolator(new android.view.animation.LinearInterpolator());
        settle.addUpdateListener(a->{
            float t=(float)a.getAnimatedValue();
            if(t>=1){if(open)position(1);else finish();}
            else position(MotionRoot.spring(start,end,Math.min(6,Math.max(-6,speed)),t*.41f));
        });
        settle.start();
    }
}
