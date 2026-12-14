package dev.drift.home;

import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** All initials fit below the preview. A continuous drag selects, release jumps. */
final class JumpPad extends LinearLayout {
    final Apps apps;
    final Home h;
    final TextView letter,total;
    final LinearLayout samples;
    final Keyboard keys;
    final LinkedHashMap<String,List<Apps.Entry>> groups=new LinkedHashMap<>();
    final List<TextView> tiles=new ArrayList<>();
    String chosen;
    JumpPad(Apps apps){
        super(apps.h);this.apps=apps;h=apps.h;
        setOrientation(VERTICAL);setGravity(Gravity.BOTTOM);
        LinearLayout head=h.stack(true);
        letter=h.label("",60);letter.setTypeface(Typeface.create("sans-serif-light",0));
        head.addView(letter,h.dp(82),-1);
        samples=h.stack(true);head.addView(samples,new LayoutParams(0,-1,1));
        total=h.label("",13);total.setGravity(Gravity.CENTER);
        addView(head,-1,h.dp(86));addView(total,-1,h.dp(32));
        keys=new Keyboard();keys.setOrientation(VERTICAL);
        addView(keys,-1,-2);
    }
    void rebuild(){
        groups.clear();
        for(Apps.Entry a:apps.all)groups.computeIfAbsent(apps.index.letter(a),k->new ArrayList<>()).add(a);
        keys.removeAllViews();tiles.clear();
        LinkedHashSet<String> letters=new LinkedHashSet<>();
        for(char ch='A';ch<='Z';ch++)letters.add(String.valueOf(ch));
        letters.addAll(groups.keySet());
        int cols=6,rows=(letters.size()+cols-1)/cols;
        int available=Math.max(h.dp(210),apps.panel.getHeight()-h.dp(130));
        int height=Math.min(h.dp(54),available/rows);
        LinearLayout row=null;int col=0;
        for(String key:letters){
            if(col%cols==0){row=h.stack(true);keys.addView(row,-1,height);}
            TextView t=h.label(key,18);t.setPadding(0,0,0,0);t.setTag(key);
            boolean active=groups.containsKey(key);
            t.setEnabled(active);t.setTextColor(active?Color.WHITE:0x49ffffff);
            t.setBackground(h.pill(active?0x20ffffff:0x07ffffff,18));
            if(active)t.setOnClickListener(v->jump(key));
            LayoutParams p=new LayoutParams(0,-1,1);int g=h.dp(3);p.setMargins(g,g,g,g);row.addView(t,p);
            tiles.add(t);col++;
        }
        if(row!=null)while(col++%cols!=0)row.addView(new Space(h),new LayoutParams(0,-1,1));
        letter.setTextColor(h.accent);total.setTextColor(h.accent);
        String previous=chosen;chosen=null;
        if(!groups.isEmpty())highlight(groups.containsKey(previous)?previous:groups.keySet().iterator().next(),false);
    }
    void highlight(String key,boolean pulse){
        if(Objects.equals(chosen,key)||!groups.containsKey(key))return;
        for(TextView t:tiles)if(t.getTag().equals(chosen)||t.getTag().equals(key)){
            boolean selected=t.getTag().equals(key);
            t.setBackground(h.pill(selected?h.accent:0x20ffffff,18));
            t.setTextColor(selected?h.ink:Color.WHITE);
            if(pulse&&!h.prefs.getBoolean("calm",false)){
                t.animate().scaleX(selected?1.1f:1).scaleY(selected?1.1f:1).setDuration(90).start();
            }
        }
        chosen=key;letter.setText(key);
        List<Apps.Entry> list=groups.get(key);
        total.setText(list.size()+(list.size()==1?" app":" apps"));
        samples.removeAllViews();
        for(int i=0;i<Math.min(list.size(),4);i++){
            Apps.Entry a=list.get(i);
            ImageView icon=new ImageView(h);icon.setContentDescription(a.title);
            apps.bind(a,icon);h.press(icon,()->apps.launch(a));h.hold(icon,()->apps.menu(a,icon));
            int size=Math.min(h.dp(43),Math.max(h.dp(34),(h.root.getWidth()-h.dp(142))/4));
            LayoutParams p=new LayoutParams(size,size);p.setMargins(h.dp(3),0,h.dp(3),0);
            samples.addView(icon,p);
        }
        if(pulse)performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
    }
    void jump(String key){
        if(!groups.containsKey(key))return;
        apps.switchTab(0,-1);
        int i=apps.index.letters.indexOf(key);
        if(i>=0){apps.index.jump(i,true);apps.index.postDelayed(apps.index.hide,650);}
    }
    final class Keyboard extends LinearLayout {
        Keyboard(){super(h);}
        public boolean onInterceptTouchEvent(MotionEvent e){return true;}
        public boolean onTouchEvent(MotionEvent e){
            int a=e.getActionMasked();
            if(a==MotionEvent.ACTION_DOWN)getParent().requestDisallowInterceptTouchEvent(true);
            if(a==MotionEvent.ACTION_CANCEL)return true;
            for(TextView t:tiles){
                View row=(View)t.getParent();
                if(t.isEnabled()&&e.getX()>=t.getLeft()-h.dp(3)&&e.getX()<t.getRight()+h.dp(3)
                    &&e.getY()>=row.getTop()&&e.getY()<row.getBottom()){
                    String key=(String)t.getTag();highlight(key,true);
                    if(a==MotionEvent.ACTION_UP)jump(key);
                    break;
                }
            }
            return true;
        }
    }
}
