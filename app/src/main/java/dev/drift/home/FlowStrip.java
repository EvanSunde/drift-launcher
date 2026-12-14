package dev.drift.home;

import android.view.*;
import android.widget.*;
import android.graphics.Color;
import java.util.List;

/** Natural Android flinging with a soft speed limit and gentle edge falloff. */
final class FlowStrip extends HorizontalScrollView {
    final Home h;
    final LinearLayout row;
    final boolean calm;
    FlowStrip(Home home,List<ContextDeck.Pick> picks,boolean ambient){
        super(home);h=home;calm=h.prefs.getBoolean("calm",false);
        setHorizontalScrollBarEnabled(false);setFillViewport(true);setOverScrollMode(OVER_SCROLL_IF_CONTENT_SCROLLS);
        row=h.stack(true);addView(row,-2,-1);
        if(ambient&&h.deck.signals.notes()){
            View note=h.apps.button(new Glyph(h,"note",Color.WHITE),"Open scratchpad",h.studio::scratchpad);
            note.setBackground(h.pill(Glass.alpha(h.accent,56),19));
            row.addView(note,h.dp(44),h.dp(44));
        }
        for(int index=0;index<Math.min(24,picks.size());index++){
            ContextDeck.Pick p=picks.get(index);
            LinearLayout cell=h.stack(false);
            ImageView icon=new ImageView(h);h.apps.bind(p.app,icon);
            cell.addView(icon,h.dp(ambient?44:42),h.dp(ambient?44:42));
            if(!ambient){
                TextView name=h.label(p.app.title,12);name.setMaxLines(1);name.setPadding(4,0,4,0);
                name.setEllipsize(android.text.TextUtils.TruncateAt.END);
                cell.addView(name,-1,h.dp(23));
            }
            cell.setContentDescription(p.app.title+" · "+p.reason);
            h.press(cell,()->{h.finder.dismiss();h.apps.launch(p.app);});
            h.hold(cell,()->{h.finder.dismiss();h.deck.feedback(p);});
            row.addView(cell,h.dp(ambient?54:76),-1);
        }
    }
    public void fling(int v){
        float max=h.dp(3400);
        super.fling((int)(max*Math.tanh(v/max)));
    }
    protected void onScrollChanged(int x,int y,int old,int top){
        super.onScrollChanged(x,y,old,top);
        if(calm||row==null)return;
        for(int i=0;i<row.getChildCount();i++){
            View view=row.getChildAt(i);
            float cx=view.getLeft()+view.getWidth()*.5f-x;
            float edge=Math.max(0,Math.min(1,Math.min(cx,getWidth()-cx)/h.dp(42)));
            float size=.82f+.18f*edge;
            view.setScaleX(size);view.setScaleY(size);view.setAlpha(.56f+.44f*edge);
        }
    }
}
