package dev.drift.home;

import android.app.Dialog;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.text.Normalizer;
import java.util.*;

/** A thumb-level command surface. It never changes the drawer's scroll, tab or query. */
final class HomeSearch {
    final Home h;
    Dialog dialog;
    EditText input;
    LinearLayout sheet,results;
    TextView action;
    ScrollView scroll;
    Runnable enter;
    int generation;
    final Map<Apps.Entry,String> labels=new IdentityHashMap<>();
    HomeSearch(Home home){h=home;}
    boolean showing(){return dialog!=null&&dialog.isShowing();}
    void dismiss(){if(showing())dialog.dismiss();}
    void show(){
        if(showing())return;
        dialog=new Dialog(h);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCanceledOnTouchOutside(true);
        Window w=dialog.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        w.setGravity(Gravity.BOTTOM);
        w.setDimAmount(.37f);w.setWindowAnimations(0);
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        sheet=h.stack(false);sheet.setBackground(new Glass(h,h.accent,32,false));
        int inset=h.dp(10);sheet.setPadding(inset,inset,inset,inset);
        View grab=new View(h);grab.setBackground(h.pill(0x5fffffff,3));
        FrameLayout grip=new FrameLayout(h);
        grip.addView(grab,new FrameLayout.LayoutParams(h.dp(36),h.dp(4),Gravity.CENTER));
        grip.setContentDescription("Close search");grip.setOnClickListener(v->dismiss());
        grip.setOnTouchListener(new SheetPull(h,dialog,sheet));
        sheet.addView(grip,-1,h.dp(24));
        scroll=new ScrollView(h);scroll.setVerticalScrollBarEnabled(false);
        results=h.stack(false);scroll.addView(results,-1,-2);
        sheet.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout field=h.stack(true);field.setPadding(h.dp(16),0,h.dp(4),0);
        field.setBackground(new Glass(h,h.accent,26,true));
        field.addView(new Glyph(h,"search",h.accent),h.dp(20),h.dp(20));
        input=new EditText(dialog.getContext());
        input.setTextColor(Color.WHITE);input.setHintTextColor(0xbfeef2ff);input.setHint("Apps, actions or math");
        input.setSingleLine();input.setTextSize(17);input.setBackground(null);
        input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH|EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        input.setPadding(h.dp(11),0,0,0);
        field.addView(input,new LinearLayout.LayoutParams(0,-1,1));
        field.addView(h.apps.button(new Glyph(h,"close",Color.WHITE),"Clear or close",()->{
            if(input.length()>0)input.setText("");else dismiss();
        }),h.dp(46),h.dp(46));
        sheet.addView(field,-1,h.dp(54));
        input.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence t,int i,int c,int n){}
            public void onTextChanged(CharSequence t,int i,int c,int n){}
            public void afterTextChanged(Editable e){render();}
        });
        input.setOnEditorActionListener((v,i,e)->{if(enter!=null)enter.run();return true;});
        FrameLayout frame=new FrameLayout(h);
        FrameLayout.LayoutParams box=new FrameLayout.LayoutParams(-1,-1);
        box.setMargins(0,0,0,h.dp(10));frame.addView(sheet,box);
        dialog.setContentView(frame);
        dialog.setOnDismissListener(d->{generation++;labels.clear();enter=null;});
        dialog.show();
        w.setLayout(Math.min(h.dp(510),Math.max(h.dp(240),h.root.getWidth()-h.dp(24))),
            Math.min(h.dp(352),Math.max(h.dp(190),Math.round(h.root.getHeight()*.52f))));
        render();
        input.requestFocus();
        input.post(()->{if(showing())h.getSystemService(InputMethodManager.class).showSoftInput(input,0);});
        if(!h.prefs.getBoolean("calm",false)){
            sheet.setAlpha(0);sheet.setTranslationY(h.dp(44));
            sheet.animate().translationY(0).alpha(1).setDuration(260)
                .setInterpolator(new android.view.animation.DecelerateInterpolator(2)).start();
        }
    }
    static String normalize(String str){
        return Normalizer.normalize(str.toLowerCase(Locale.ROOT),Normalizer.Form.NFD)
            .replaceAll("\\p{M}","").replaceAll("[^\\p{L}\\p{N}]+"," ").trim();
    }
    static int score(String name,String term){
        if(term.isEmpty())return 0;
        if(name.equals(term))return 100;
        if(name.startsWith(term))return 85;
        if(name.contains(" "+term))return 76;
        if(name.contains(term))return 66;
        StringBuilder initials=new StringBuilder();
        for(int i=0;i<name.length();i++)if(i==0||name.charAt(i-1)==' ')initials.append(name.charAt(i));
        if(initials.toString().startsWith(term))return 60;
        if(term.length()<3)return 0;
        int j=0;
        for(int i=0;i<name.length();i++)if(name.charAt(i)==term.charAt(j)&&++j==term.length())return 32;
        return 0;
    }
    void header(String text){
        TextView t=h.label(text,13);t.setTextColor(h.accent);t.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        t.setPadding(h.dp(10),0,0,0);t.setTypeface(Typeface.create("sans-serif-medium",0));
        results.addView(t,-1,h.dp(34));
    }
    void invoke(Runnable r){dismiss();r.run();}
    void tile(LinearLayout row,View symbol,String title,Runnable run){
        LinearLayout cell=h.stack(false);
        cell.addView(symbol,h.dp(39),h.dp(39));
        TextView caption=h.label(title,12);caption.setMaxLines(1);caption.setEllipsize(TextUtils.TruncateAt.END);
        caption.setPadding(3,0,3,0);cell.addView(caption,-1,h.dp(27));
        h.press(cell,()->invoke(run));
        row.addView(cell,new LinearLayout.LayoutParams(0,h.dp(74),1));
    }
    void quick(LinearLayout row,String icon,String title,Runnable action){
        FrameLayout bg=new FrameLayout(h);bg.setBackground(h.pill(Glass.alpha(h.accent,36),15));
        bg.addView(new Glyph(h,icon,h.accent),new FrameLayout.LayoutParams(h.dp(20),h.dp(20),Gravity.CENTER));
        tile(row,bg,title,action);
    }
    void idle(){
        List<ContextDeck.Pick> picks=h.deck.picks(false);
        if(!picks.isEmpty()){
            header("Suggested");
            results.addView(new FlowStrip(h,picks,false),-1,h.dp(72));
        }else{
            header("Try a command");
            LinearLayout hints=h.stack(true);
            for(String hint:new String[]{"15 min","5 ft in cm","WiFi"}){
                TextView hintView=h.label(hint,14);hintView.setTextColor(h.accent);
                hintView.setBackground(h.pill(0x17ffffff,20));
                h.press(hintView,()->{input.setText(hint);input.setSelection(input.length());});
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,h.dp(42),1);
                p.setMargins(h.dp(4),0,h.dp(4),0);hints.addView(hintView,p);
            }
            results.addView(hints,-1,h.dp(58));
        }
        header("Quick actions");
        LinearLayout tools=h.stack(true);
        quick(tools,"note","Note",h.studio::scratchpad);
        quick(tools,"clock","Alarm",()->h.open(new Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS)));
        quick(tools,"scan","Scan",()->{if(h.assist.enabled())h.assist.pick();else h.assist.show();});
        quick(tools,"shuffle","Shuffle",()->h.move(2));
        results.addView(tools,-1,h.dp(76));
    }
    void render(){
        if(!showing())return;
        int version=++generation;
        String raw=input.getText().toString().trim().toLowerCase(Locale.ROOT);
        results.removeAllViews();enter=null;scroll.scrollTo(0,0);
        if(raw.isEmpty()){idle();return;}
        action=h.label("",16);action.setMaxLines(2);action.setEllipsize(TextUtils.TruncateAt.END);
        boolean has=Commands.show(h,action,raw)||h.assist.search(action,raw);
        if(has){
            TextView view=action;
            View container=h.apps.button(new Glyph(h,"next",h.accent),"Run",()->invoke(view::performClick));
            LinearLayout answer=h.stack(true);
            TextView caption=h.label(view.getText().toString(),16);
            caption.setMaxLines(2);caption.setEllipsize(TextUtils.TruncateAt.END);caption.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            answer.setBackground(h.pill(Glass.alpha(h.accent,48),20));
            answer.addView(caption,new LinearLayout.LayoutParams(0,-1,1));answer.addView(container,h.dp(48),-1);
            enter=()->invoke(view::performClick);h.press(answer,enter);
            results.addView(answer,-1,h.dp(62));
        }
        Map<Apps.Entry,Integer> scores=new IdentityHashMap<>();
        List<Apps.Entry> hits=new ArrayList<>();
        String term=normalize(raw);
        for(Apps.Entry a:h.apps.all){
            String label=labels.computeIfAbsent(a,k->normalize(k.title));
            int value=score(label,term);
            if(value==0&&!term.isEmpty()&&Categories.names[h.apps.categories.assigned(a)].toLowerCase(Locale.ROOT).startsWith(term))value=45;
            if(value>0){
                if(h.prefs.getBoolean("learn",false))value+=Math.min(7,h.prefs.getInt(h.apps.bucket(a),0));
                scores.put(a,value);hits.add(a);
            }
        }
        hits.sort((a,b)->Integer.compare(scores.get(b),scores.get(a)));
        if(hits.isEmpty()){if(!has)header("No matches");return;}
        if(!has)header("Best match");
        for(int i=0;i<Math.min(16,hits.size());i++){
            Apps.Entry a=hits.get(i);
            LinearLayout row=h.stack(true);row.setPadding(h.dp(10),0,h.dp(12),0);
            ImageView icon=new ImageView(h);h.apps.bind(a,icon);
            row.addView(icon,h.dp(38),h.dp(38));
            TextView label=h.label(a.title,15);label.setGravity(Gravity.CENTER_VERTICAL);
            label.setMaxLines(1);label.setEllipsize(TextUtils.TruncateAt.END);
            row.addView(label,new LinearLayout.LayoutParams(0,-1,1));
            row.addView(new Glyph(h,i==0?"next":"right",i==0?h.accent:0x70ffffff),h.dp(18),h.dp(18));
            Runnable launch=()->invoke(()->h.apps.launch(a));h.press(row,launch);
            h.hold(row,()->{dismiss();h.apps.menu(a,h.bottom);});
            if(i==0&&!has){row.setBackground(h.pill(Glass.alpha(h.accent,38),20));enter=launch;}
            results.addView(row,-1,h.dp(56));
            if(i==0&&a.component!=null&&!has&&term.length()>=2)shortcuts(a,version);
        }
    }
    void shortcuts(Apps.Entry a,int version){
        results.postDelayed(()->{
            if(version!=generation||!showing())return;
            Apps.worker.execute(()->{
                try{
                    LauncherApps api=h.getSystemService(LauncherApps.class);
                    if(!api.hasShortcutHostPermission())return;
                    LauncherApps.ShortcutQuery q=new LauncherApps.ShortcutQuery().setPackage(a.component.getPackageName())
                        .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC|LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST);
                    List<ShortcutInfo> links=api.getShortcuts(q,android.os.Process.myUserHandle());
                    if(links==null||links.isEmpty())return;
                    h.main.post(()->{
                        if(version!=generation||!showing())return;
                        LinearLayout line=h.stack(true);
                        for(ShortcutInfo shortcut:links){
                            if(!shortcut.isEnabled())continue;
                            TextView chip=h.label(String.valueOf(shortcut.getShortLabel()),12);
                            chip.setMaxLines(1);chip.setEllipsize(TextUtils.TruncateAt.END);
                            chip.setBackground(h.pill(0x18ffffff,20));chip.setTextColor(h.accent);
                            h.press(chip,()->invoke(()->{
                                try{api.startShortcut(shortcut,null,null);}catch(RuntimeException ex){h.say("Shortcut unavailable");}
                            }));
                            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,h.dp(40),1);
                            p.setMargins(4,0,4,0);line.addView(chip,p);
                            if(line.getChildCount()==3)break;
                        }
                        if(line.getChildCount()>0)results.addView(line,2,new LinearLayout.LayoutParams(-1,h.dp(50)));
                    });
                }catch(RuntimeException ignored){}
            });
        },130);
    }
}
