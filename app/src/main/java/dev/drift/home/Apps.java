package dev.drift.home;

import android.content.*;
import android.content.pm.LauncherApps.ShortcutQuery;
import android.content.pm.*;
import android.graphics.drawable.*;
import android.graphics.*;
import android.net.Uri;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;

final class Apps extends BaseAdapter {
    final Home h;
    final EditText query;
    final Glide grid;
    final List<Entry> visible=new ArrayList<>(),all=new ArrayList<>();
    static final ExecutorService worker=Executors.newSingleThreadExecutor();
    final TextView title, count, jumpTab, alpha, grouped, empty;
    final Categories categories;
    final FrameLayout panel;
    final View layoutButton;
    int group=-1,tab;
    final Index index;
    final LinearLayout bar, tabs;
    final FrameLayout navigation;
    final View indicator;
    final View clear;
    final TextView command;
    final LinearLayout suggestions;
    final JumpPad pad;
    static final class Entry {
        String title,key;
        ComponentName component;
        Bitmap icon,mono;
        IconGlass glass;
        int hue;
        int category=15;
    }
    Apps(Home home){
        h=home;
        View handle=new View(h);
        handle.setBackground(h.pill(0x55ffffff,3));
        h.drawer.addView(handle,h.dp(42),h.dp(4));
        LinearLayout top=h.stack(true);
        title=h.label("All apps",29);
        title.setMaxLines(1);title.setAutoSizeTextTypeUniformWithConfiguration(15,29,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        h.press(title,()->{if(group>=0)switchTab(1,-1);else currentGrid().smoothScrollToPosition(0);});
        title.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        title.setLetterSpacing(-.035f);
        top.addView(title,new LinearLayout.LayoutParams(0,-1,1));
        count=h.label("",13);top.addView(count,-2,-1);
        Glyph layout=new Glyph(h,"grid",Color.WHITE);

        layoutButton=button(layout,"Change grid density",()->{
            int columns=gridColumns()==4?5:4;
            h.prefs.edit().putInt("columns",columns).apply();
            density();
        });
        top.addView(layoutButton,h.dp(48),h.dp(48));
        top.addView(button(new Glyph(h,"down",Color.WHITE),"Close drawer",()->h.settle(false,false)),h.dp(48),h.dp(48));
        h.drawer.addView(top,-1,h.dp(62));
        tabs=h.stack(true);
        tab=0;

        navigation=new FrameLayout(h);
        navigation.setBackground(h.pill(0x1affffff,32));
        indicator=new View(h);
        indicator.setBackground(h.pill(h.accent,26));
        navigation.addView(indicator,new FrameLayout.LayoutParams(1,h.dp(48),Gravity.CENTER_VERTICAL));
        tabs.setPadding(h.dp(5),0,h.dp(5),0);
        alpha=h.label("A–Z",14);grouped=h.label("Categories",14);jumpTab=h.label("Jump",14);
        for(TextView t:new TextView[]{alpha,jumpTab,grouped}){
            int mode=t==alpha?0:t==jumpTab?2:1;
            t.setPadding(0,0,0,0);
            t.setMaxLines(1);t.setAutoSizeTextTypeUniformWithConfiguration(10,14,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            h.press(t,()->{if(mode!=tab)t.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);switchTab(mode,-1);});
            tabs.addView(t,new LinearLayout.LayoutParams(0,h.dp(50),mode==1?1.47f:mode==2?1.08f:.8f));
        }
        tabs.addView(button(new Glyph(h,"search",Color.WHITE),"Search apps",this::startSearch),h.dp(48),h.dp(50));
        navigation.addView(tabs,-1,-1);
        tabs.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->updateIndicator(false));
        command=h.label("",17);command.setVisibility(View.GONE);
        command.setMaxLines(1);command.setEllipsize(TextUtils.TruncateAt.END);
        h.drawer.addView(command,-1,h.dp(56));
        suggestions=h.stack(true);suggestions.setVisibility(View.GONE);
        h.drawer.addView(suggestions,-1,h.dp(72));
        panel=new FrameLayout(h);
        categories=new Categories(this);
        panel.addView(categories.view,-1,-1);
        categories.view.setVisibility(View.GONE);
        grid=new Glide(this);
        grid.setVerticalScrollBarEnabled(false);
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setSelector(h.pill(0x1fffffff,22));
        density();grid.setAdapter(this);
        grid.setOnItemClickListener((p,v,i,id)->launch(visible.get(i)));
        grid.setOnItemLongClickListener((p,v,i,id)->{menu(visible.get(i),v);return true;});
        FrameLayout.LayoutParams gp=new FrameLayout.LayoutParams(-1,-1);
        panel.addView(grid,gp);
        empty=h.label("Preparing apps…",16);panel.addView(empty,-1,-1);
        empty.setVisibility(View.VISIBLE);
        index=new Index();panel.addView(index);rail();
        pad=new JumpPad(this);pad.setVisibility(View.GONE);panel.addView(pad,-1,-1);
        h.drawer.addView(panel,new LinearLayout.LayoutParams(-1,0,1));
        grid.setOnScrollListener(index);
        bar=h.stack(true);
        bar.setPadding(h.dp(16),0,h.dp(4),0);
        bar.addView(new Glyph(h,"search",Color.WHITE),h.dp(21),h.dp(21));
        query=new EditText(h);
        query.setHint("Apps, math or actions");query.setSingleLine();query.setPadding(h.dp(22),0,h.dp(16),0);
        query.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        query.setOnEditorActionListener((v,action,event)->{
            if(command.getVisibility()==View.VISIBLE)command.performClick();
            else if(!visible.isEmpty()&&query.length()>0)launch(visible.get(0));
            return true;
        });
        query.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){}
            public void afterTextChanged(Editable s){filter();}
        });
        query.setBackground(null);query.setPadding(h.dp(12),0,0,0);
        bar.addView(query,new LinearLayout.LayoutParams(0,-1,1));
        clear=button(new Glyph(h,"close",Color.WHITE),"Close search",this::endSearch);
        clear.setVisibility(View.INVISIBLE);
        bar.addView(clear,h.dp(48),h.dp(48));
        navigation.addView(bar,-1,-1);bar.setVisibility(View.GONE);
        h.drawer.addView(navigation,-1,h.dp(58));
    }
    void rail(){
        int height=Math.min(292,Math.max(182,h.getResources().getConfiguration().screenHeightDp/3));
        FrameLayout.LayoutParams params=new FrameLayout.LayoutParams(h.dp(26),h.dp(height),Gravity.BOTTOM|
            (h.prefs.getBoolean("leftRail",false)?Gravity.LEFT:Gravity.RIGHT));
        params.bottomMargin=h.dp(18);index.setLayoutParams(params);
    }
    static int order(int mode){return mode==0?0:mode==2?1:2;}
    void updateIndicator(boolean animate){
        TextView t=tab==0?alpha:tab==1?grouped:jumpTab;
        if(t.getWidth()==0)return;
        if(indicator.getLayoutParams().width!=t.getWidth()){
            indicator.getLayoutParams().width=t.getWidth();indicator.requestLayout();
        }
        indicator.setBackground(h.pill(h.accent,26));
        indicator.animate().cancel();
        if(animate)indicator.animate().translationX(t.getLeft()).setDuration(230)
                .setInterpolator(new android.view.animation.OvershootInterpolator(.5f)).start();
        else indicator.setTranslationX(t.getLeft());
    }
    void startSearch(){
        tabs.setVisibility(View.INVISIBLE);indicator.setVisibility(View.INVISIBLE);
        bar.setVisibility(View.VISIBLE);clear.setVisibility(View.VISIBLE);
        bar.setAlpha(.4f);bar.animate().alpha(1).setDuration(165).start();
        query.requestFocus();filter();gridTop();
        query.post(()->{if(query.hasFocus()&&h.active)h.getSystemService(android.view.inputmethod.InputMethodManager.class).showSoftInput(query,0);});
    }
    void endSearch(){
        query.clearFocus();h.getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(query.getWindowToken(),0);
        if(query.length()>0)queryClear();
        bar.setVisibility(View.GONE);tabs.setVisibility(View.VISIBLE);indicator.setVisibility(View.VISIBLE);filter();
    }
    GridView currentGrid(){return categories.view.getVisibility()==View.VISIBLE?categories.view:grid;}
    void switchTab(int t,int selected){switchTab(t,selected,0);}
    void switchTab(int t,int selected,float velocity){
        int direction=Integer.signum(order(t)-order(tab));
        tab=t;group=selected;
        updateIndicator(!h.prefs.getBoolean("calm",false));
        if(bar.getVisibility()==View.VISIBLE)endSearch();else filter();
        if(selected>=0||tab!=1)gridTop();
        panel.animate().cancel();
        if(h.prefs.getBoolean("calm",false)||h.progress==0){
            panel.setAlpha(1);panel.setTranslationX(0);
        }else{
            panel.setAlpha(.68f);panel.setTranslationX(direction*h.dp(52));
            float speed=Math.min(12,Math.abs(velocity)/Math.max(1,h.dp(110)));
            panel.animate().alpha(1).translationX(0).setDuration(350)
                .setInterpolator(time->time==1?1:MotionRoot.spring(0,1,speed,time*.35f)).start();
        }
    }
    boolean back(){
        if(bar.getVisibility()==View.VISIBLE){endSearch();return true;}
        if(group>=0){switchTab(1,-1);return true;}
        return false;
    }
    void queryClear(){query.setText("");}
    void gridTop(){grid.landing=-1;grid.setSelection(0);}
    int gridColumns(){return h.prefs.getInt("columns",4);}
    void density(){
        int n=gridColumns();
        grid.setNumColumns(n);grid.setVerticalSpacing(h.dp(n==4?6:2));
        grid.setPadding(h.dp(6),h.dp(10),h.dp(6),h.dp(12));
        if(grid.getAdapter()!=null){grid.setAdapter(this);grid.setOnScrollListener(index);}
    }
    View button(View icon,String description,Runnable action){
        FrameLayout f=new FrameLayout(h);
        f.addView(icon,new FrameLayout.LayoutParams(h.dp(22),h.dp(22),Gravity.CENTER));
        f.setContentDescription(description);h.press(f,action);return f;
    }
    // Rasterize once per inventory revision. Keep grid binding independent of package I/O.
    String loaded="";
    void refresh(){
        worker.execute(()->{
            if(h.isDestroyed())return;
            PackageManager pm=h.getPackageManager();
            List<ResolveInfo> rows=pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0);
            StringBuilder signature=new StringBuilder();
            for(ResolveInfo r:rows)signature.append(r.activityInfo.packageName).append('/')
                .append(r.activityInfo.name).append(':').append(r.activityInfo.applicationInfo.sourceDir).append(';');
            String id=signature.toString();
            if(!id.isEmpty() && id.equals(loaded))return;
            int side=Math.min(h.dp(48),Math.max(24,(int)Math.sqrt(4_000_000.0/Math.max(1,rows.size()))));
            List<Entry> found=new ArrayList<>();
            for(ResolveInfo r:rows){
                if(h.isDestroyed())return;
                if(h.getPackageName().equals(r.activityInfo.packageName))continue;
                Entry a=new Entry();
                a.component=new ComponentName(r.activityInfo.packageName,r.activityInfo.name);
                a.key=a.component.flattenToString();
                a.title=r.activityInfo.packageName;
                a.icon=Bitmap.createBitmap(side,side,Bitmap.Config.ARGB_8888);
                Canvas c=new Canvas(a.icon);
                try{
                    a.title=r.loadLabel(pm).toString();
                    Drawable d=r.loadIcon(pm).mutate();
                    d.setBounds(0,0,side,side);d.draw(c);
                    if(android.os.Build.VERSION.SDK_INT>=33 && d instanceof AdaptiveIconDrawable){
                        try{
                            Drawable mono=((AdaptiveIconDrawable)d).getMonochrome();
                            if(mono!=null){
                                Bitmap stencil=Bitmap.createBitmap(side,side,Bitmap.Config.ALPHA_8);
                                int inset=side/4;
                                mono.setBounds(-inset,-inset,side+inset,side+inset);
                                mono.draw(new Canvas(stencil));
                                stencil.prepareToDraw();a.mono=stencil;
                            }
                        }catch(RuntimeException ignored){ /* Keep the full-color icon. */ }
                    }
                }catch(RuntimeException unavailable){
                    Drawable d=pm.getDefaultActivityIcon();
                    d.setBounds(0,0,side,side);d.draw(c);
                }
                a.category=Categories.infer(a.title,r.activityInfo.packageName,r.activityInfo.applicationInfo.category);
                a.hue=Glass.sample(a.icon,0);
                a.icon.prepareToDraw();found.add(a);
            }
            found.sort((a,b)->a.title.compareToIgnoreCase(b.title));
            loaded=id;
            h.main.post(()->{
                if(h.isDestroyed())return;
                all.clear();all.addAll(found);categories.rebuild();filter();dock();h.deck.railKey="";h.deck.fingerprint="";h.deck.refresh();h.finder.render();
            });
        });
    }
    String bucket(Entry a){
        return "rank."+(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)/6)+"."+a.key;
    }
    void suggestions(boolean show){
        suggestions.removeAllViews();suggestions.setVisibility(View.GONE);
        if(!show)return;
        List<ContextDeck.Pick> picks=h.deck.picks(false);
        if(picks.isEmpty())return;
        suggestions.addView(new FlowStrip(h,picks,false),-1,-1);
        suggestions.setVisibility(View.VISIBLE);
    }
    void filter(){
        String term=query.getText().toString().trim().toLowerCase(Locale.ROOT);
        visible.clear();
        boolean searching=!term.isEmpty();
        boolean open=bar.getVisibility()==View.VISIBLE;
        boolean jump=tab==2&&!open&&!searching;
        boolean cards=tab==1 && group<0 && !open && !searching;
        boolean action=Commands.show(h,command,term)||h.assist.search(command,term);
        suggestions(open&&!searching);
        List<Entry> source=searching||open?all:group>=0?categories.members.get(group):all;
        for(Entry a:source)if(a.title.toLowerCase(Locale.ROOT).contains(term)
            ||Categories.names[categories.assigned(a)].toLowerCase(Locale.ROOT).startsWith(term)) visible.add(a);
        categories.view.setVisibility(cards?View.VISIBLE:View.GONE);
        pad.setVisibility(jump?View.VISIBLE:View.GONE);if(jump)pad.rebuild();
        grid.setVisibility(cards||jump?View.GONE:View.VISIBLE);
        layoutButton.setVisibility(cards||jump?View.GONE:View.VISIBLE);
        title.setText(searching?"Results":open?"Search":cards?"Categories":group>=0?"‹  "+Categories.names[group]:jump?"Jump to letter":"All apps");
        if(!term.isEmpty() && h.prefs.getBoolean("learn",false)){
            Map<Entry,Integer> weights=new HashMap<>();
            for(Entry a:visible)weights.put(a,h.prefs.getInt(bucket(a),0));
            visible.sort((a,b)->Integer.compare(weights.get(b),weights.get(a)));
        }
        if(!term.isEmpty())visible.sort(Comparator.comparingInt(a->{int i=a.title.toLowerCase(Locale.ROOT).indexOf(term);return i<0?999:i;}));
        count.setText(String.valueOf(visible.size()));

        int i=0;
        for(TextView t:new TextView[]{alpha,grouped,jumpTab}){
            boolean active=i++==tab&&!searching;
            t.setTextColor(active?h.ink:0xddffffff);t.setSelected(active);
        }
        empty.setText("No matching apps");
        empty.setVisibility(visible.isEmpty()&&!action?View.VISIBLE:View.GONE);
        index.rebuild();
        if(searching)gridTop();
        notifyDataSetChanged();
    }
    boolean returnHome;
    void launch(Entry a){
        try{
            h.startActivity(Intent.makeMainActivity(a.component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
        }catch(RuntimeException e){h.say("App unavailable");return;}
        returnHome=h.shelf.progress>0||h.progress>0;
        if(h.prefs.getBoolean("learn",false)){
            String key=bucket(a);
            h.deck.learnNext(a);
            String routine="routine."+h.prefs.getInt("mode",0)+"."+a.key;
            h.prefs.edit().putInt(routine,h.prefs.getInt(routine,0)+1).putInt(key,h.prefs.getInt(key,0)+1).putLong("lastUsed."+a.key,System.currentTimeMillis()).apply();
        }
    }
    // Wait until Android finishes the launch transition. Never collapse under a finger or a starting window.
    void resetAfterLaunch(){
        if(!returnHome)return;
        returnHome=false;
        if(h.shelf.progress>0)h.shelf.finish();
        if(h.progress>0){
            if(h.slide!=null)h.slide.cancel();
            h.position(0);
            if(bar.getVisibility()==View.VISIBLE)endSearch();
            if(tab!=0)switchTab(0,-1);
        }
    }
    List<Entry> pins(){
        List<Entry> result=new ArrayList<>();
        String saved=h.prefs.getString("pins",null);
        if(saved==null){
            for(String match:new String[]{"phone","dialer","messages","chrome","camera","photos","settings"})
                for(Entry a:all)if(result.size()<4 && a.title.equalsIgnoreCase(match)) {result.add(a);break;}
            for(Entry a:all)if(result.size()<4&&!result.contains(a))result.add(a);
            if(!result.isEmpty())save(result);
        } else for(String key:saved.split("\\|"))for(Entry a:all)if(a.key.equals(key))result.add(a);
        return result;
    }
    void save(List<Entry> list){
        List<String> keys=new ArrayList<>();
        for(Entry a:list)keys.add(a.key);
        h.prefs.edit().putString("pins",TextUtils.join("|",keys)).apply();
        h.deck.refresh();
    }
    void chooseDock(){h.folders.choose(null);}
    void replacePin(Entry next){
        Studio.Sheet s=h.studio.new Sheet("Replace a dock app");
        s.note("Tap the app to replace with "+next.title+".");
        List<Entry> list=pins();int i=0;
        for(Entry app:list){
            if(i++%3==0)s.row();
            ImageView icon=new ImageView(h);bind(app,icon);
            s.tile(icon,app.title,()->{list.set(list.indexOf(app),next);save(list);dock();filter();});
        }
        s.show();
    }
    void reorder(int from,int to){
        List<Entry> list=pins();
        if(from==to||from<0||to<0||Math.max(from,to)>=list.size())return;
        list.add(to,list.remove(from));save(list);dock();filter();
        for(int i=0;i<h.dock.getChildCount();i++){
            View child=h.dock.getChildAt(i);
            if(i==to){child.setScaleX(1.12f);child.setScaleY(1.12f);}
            child.animate().scaleX(1).scaleY(1).setDuration(180).start();
        }
    }
    void menu(Entry a,View anchor){
        List<Entry> list=pins();boolean pinned=list.contains(a);
        Studio.Sheet s=h.studio.new Sheet(a.title);
        s.compact(Glass.sample(a.icon,h.accent));
        ImageView logo=new ImageView(h);bind(a,logo);
        LinearLayout head=h.stack(true);
        View caption=s.body.getChildAt(0);s.body.removeView(caption);
        head.addView(logo,h.dp(32),h.dp(32));
        head.addView(caption,new LinearLayout.LayoutParams(0,-2,1));
        if(pinned)head.addView(button(new Glyph(h,"first",h.accent),"Move to first position",()->{
            s.dialog.dismiss();list.remove(a);list.add(0,a);save(list);dock();filter();
        }),h.dp(48),h.dp(48));
        s.body.addView(head,0,new LinearLayout.LayoutParams(-1,-2));
        TextView category=h.label(Categories.names[categories.assigned(a)]+"    ›",13);
        category.setContentDescription("Change category, "+Categories.names[categories.assigned(a)]);
        category.setGravity(Gravity.CENTER_VERTICAL);category.setTextColor(s.tone);
        h.press(category,()->{s.dialog.dismiss();categories.move(a);});
        s.body.addView(category,-1,h.dp(46));
        if(a.component!=null){
            String pkg=a.component.getPackageName();
            Playback.previews(h,s,pkg);
            if(h.player.media!=null&&pkg.equals(h.player.media.getPackageName())){
                h.player.attach(s,pkg);
            }
        }
        LauncherApps service=h.getSystemService(LauncherApps.class);
        try{
            if(service.hasShortcutHostPermission()){
                ShortcutQuery request=new ShortcutQuery()
                        .setPackage(a.component.getPackageName())
                        .setQueryFlags(ShortcutQuery.FLAG_MATCH_DYNAMIC|ShortcutQuery.FLAG_MATCH_MANIFEST);
                List<ShortcutInfo> shortcuts=service.getShortcuts(request,android.os.Process.myUserHandle());
                if(shortcuts!=null)for(ShortcutInfo shortcut:shortcuts.subList(0,Math.min(3,shortcuts.size()))){
                    if(!shortcut.isEnabled())continue;
                    LinearLayout action=h.stack(true);action.setPadding(h.dp(8),0,h.dp(8),0);
                    Drawable badge=null;
                    try{badge=service.getShortcutIconDrawable(shortcut,h.getResources().getDisplayMetrics().densityDpi);}
                    catch(RuntimeException ignored){}
                    View symbol;
                    if(badge==null)symbol=new Glyph(h,"next",s.tone);
                    else{ImageView app=new ImageView(h);app.setImageDrawable(badge);symbol=app;}
                    action.addView(symbol,h.dp(24),h.dp(24));
                    TextView label=h.label(String.valueOf(shortcut.getShortLabel()),14);
                    label.setMaxLines(1);label.setEllipsize(TextUtils.TruncateAt.END);
                    label.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
                    action.addView(label,new LinearLayout.LayoutParams(0,-1,1));
                    h.press(action,()->{
                        s.dialog.dismiss();
                        try{service.startShortcut(shortcut,null,null);}
                        catch(RuntimeException e){h.say("Shortcut unavailable");}
                    });
                    s.body.addView(action,-1,h.dp(46));
                }
            }
        }catch(RuntimeException ignored){}
        s.row();
        s.tile(pinned?"remove":"home",pinned?"Undock":"Dock",()->{
            if(pinned)list.remove(a);
            else if(list.size()>=5){replacePin(a);return;}
            else list.add(a);
            save(list);dock();filter();
        });
        s.tile("folder","Folder",()->{if(pinned)folder(a);else assign(a);});
        s.tile("info","Info",()->h.open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+a.component.getPackageName()))));
        s.present(anchor);
        ((MotionRoot)h.root).follow(s);
    }
    Set<String> members(Entry cover){
        return h.folders.members(cover);
    }
    void assign(Entry a){
        Studio.Sheet s=h.studio.new Sheet("Choose a cover");
        s.note("Tap a dock icon below to add or remove "+a.title+". Swipe up on that icon at home to open its folder.");
        int i=0;
        for(Entry cover:pins()){
            if(i++%3==0)s.row();
            ImageView icon=new ImageView(h);bind(cover,icon);
            Set<String> set=new HashSet<>(h.prefs.getStringSet("folder."+cover.key,Collections.emptySet()));
            s.tile(icon,(set.contains(a.key)?"✓ ":"")+cover.title,()->{
                if(!set.add(a.key))set.remove(a.key);
                h.prefs.edit().putStringSet("folder."+cover.key,set).apply();
                dock();h.say(set.contains(a.key)?"Added to "+cover.title:"Removed from "+cover.title);
            });
        }
        if(i==0)s.note("Pin a dock app first.");
        s.show();
    }
    void folder(Entry cover){h.folders.open(cover);}
    void edit(Entry cover){h.folders.choose(cover);}
    Entry coverAt(MotionEvent event){
        Rect rect=new Rect();
        for(int i=0;i<h.dock.getChildCount();i++){
            View child=h.dock.getChildAt(i);
            if(child.getGlobalVisibleRect(rect)&&rect.contains((int)event.getRawX(),(int)event.getRawY()))
                for(Entry a:all)if(child.getTag()==a.icon && !members(a).isEmpty())return a;
        }
        return null;
    }
    void dock(){
        h.dock.removeAllViews();
        for(Entry a:pins()){
            ImageView icon=new ImageView(h);
            icon.setPadding(0,0,0,0);
            icon.setContentDescription(a.title);bind(a,icon);
            h.press(icon,()->launch(a));h.hold(icon,()->menu(a,icon));
            FrameLayout cell=new FrameLayout(h);cell.setTag(a.icon);
            cell.addView(icon,new FrameLayout.LayoutParams(h.dp(56),h.dp(56),Gravity.CENTER));
            if(!members(a).isEmpty()){
                icon.setContentDescription(a.title+", swipe up for folder");
                View marker=new View(h);marker.setBackground(h.pill(0xcdffffff,3));
                FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(h.dp(14),h.dp(3),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
                lp.bottomMargin=h.dp(2);cell.addView(marker,lp);
            }
            h.dock.addView(cell,new LinearLayout.LayoutParams(0,h.dp(70),1));
        }
        if(h.dock.getChildCount()==0){
            TextView t=h.label("Hold an app and choose Dock",15);
            h.press(t,()->h.settle(true,false));h.dock.addView(t,-1,-1);
        }
    }
    void recolor(){
        notifyDataSetChanged();categories.notifyDataSetChanged();
        if(!all.isEmpty())dock();
        h.deck.railKey="";h.deck.fingerprint="";h.deck.refresh();
    }
    // Keep a single drawable per recycled slot and reuse the worker's alpha stencil.
    static final class Themed extends Drawable {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        Bitmap mask;
        IconGlass glass;
        int ink;
        void bind(Bitmap next,IconGlass surface,int foreground){
            if(next==mask&&surface==glass&&ink==foreground)return;
            mask=next;glass=surface;ink=foreground;invalidateSelf();
        }
        public void draw(Canvas c){
            glass.size(getBounds());glass.draw(c);
            paint.setColor(ink);c.drawBitmap(mask,null,glass.inner,paint);
        }
        public void setAlpha(int alpha){}
        public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);}
        public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
    static final class Lens extends BitmapDrawable {
        final IconGlass glass;
        Lens(Home h,Bitmap icon,IconGlass material){
            super(h.getResources(),icon);glass=material;
        }
        public void draw(Canvas c){
            glass.size(getBounds());glass.draw(c);
            c.save();c.scale(.715f,.715f,glass.inner.centerX(),glass.inner.centerY());super.draw(c);c.restore();
        }
    }
    void bind(Entry a,ImageView v){
        boolean themed=a.mono!=null&&h.prefs.getBoolean("themed",true);
        int palette=h.sky.shown==null?h.accent:h.sky.shown.accent;
        int glow=h.prefs.getBoolean("appGlow",false)&&a.hue!=0?a.hue:palette;
        if(a.glass==null||a.glass.color!=glow||a.glass.accent!=palette||a.glass.themed!=themed)
            a.glass=new IconGlass(glow,palette,themed);
        if(themed){
            Themed badge=v.getTag() instanceof Themed?(Themed)v.getTag():new Themed();
            badge.bind(a.mono,a.glass,h.ink);
            if(v.getDrawable()!=badge){v.setImageDrawable(badge);v.setTag(badge);}
        }else if(a.icon!=null&&h.prefs.getBoolean("lens",true)){
            if(v.getTag()!=a.icon||!(v.getDrawable() instanceof Lens)||((Lens)v.getDrawable()).glass!=a.glass){
                v.setImageDrawable(new Lens(h,a.icon,a.glass));v.setTag(a.icon);
            }
        }else if(v.getTag()!=a.icon||v.getDrawable() instanceof Lens){
            v.setImageBitmap(a.icon);v.setTag(a.icon);
        }
    }
    final class Index extends View implements AbsListView.OnScrollListener {
        final List<String> letters=new ArrayList<>();
        final List<Integer> starts=new ArrayList<>();

        int active=-1;

        boolean scrolling, scrubbing, aiming;
        String highlight;
        final Runnable hide=()->{
            if(!scrolling&&!scrubbing&&!grid.track)light(null);
        };
        Index(){
            super(h);setAlpha(0);
            setContentDescription("Drag to jump through the alphabet");
        }
        void light(String key){
            if(Objects.equals(key,highlight))return;
            highlight=key;
            for(int i=0;i<grid.getChildCount();i++){
                int pos=grid.getFirstVisiblePosition()+i;
                if(pos>=visible.size())continue;
                View child=grid.getChildAt(i);
                float opacity=key==null||letter(visible.get(pos)).equals(key)?1:.38f;
                child.animate().alpha(opacity).setDuration(h.prefs.getBoolean("calm",false)?0:key==null?180:95).start();
            }
        }
        String letter(Entry a){
            if(a.title.isEmpty())return "#";
            int ch=a.title.codePointAt(0);
            return Character.isLetter(ch)?new String(Character.toChars(Character.toUpperCase(ch))):"#";
        }
        void rebuild(){
            stopScrub();starts.clear();letters.clear();
            if(query.length()==0 && bar.getVisibility()!=View.VISIBLE && tab==0)for(int i=0;i<visible.size();i++){
                String key=letter(visible.get(i));
                if(letters.isEmpty()||!letters.get(letters.size()-1).equals(key)){letters.add(key);starts.add(i);}
            }
            setVisibility(letters.size()>1?VISIBLE:GONE);
            removeCallbacks(hide);light(null);active=-1;scrolling=scrubbing=false;
            animate().cancel();setAlpha(0);
            invalidate();
        }
        void show(int section,float at){
            if(section<0||section>=letters.size()||getVisibility()!=VISIBLE)return;
            removeCallbacks(hide);
            active=section;
            light(letters.get(section));
        }
        public void onScrollStateChanged(AbsListView v,int state){
            scrolling=state!=SCROLL_STATE_IDLE;
            if(scrolling)onScroll(v,v.getFirstVisiblePosition(),v.getChildCount(),v.getCount());
            else{if(!grid.track)grid.scroll=false;removeCallbacks(hide);postDelayed(hide,340);}
        }
        public void onScroll(AbsListView v,int first,int count,int total){
            if(!scrolling||scrubbing||letters.isEmpty()||count==0||grid.getChildCount()==0)return;
            if(grid.track||grid.scroll){grid.lightUnderFinger();return;}
            View row=grid.getChildAt(0);
            float partial=Math.min(1,Math.max(0,-row.getTop()/(float)Math.max(1,row.getHeight())));
            int actual=Math.min(visible.size()-1,first+(partial>.68f?gridColumns():0));
            int idx=Collections.binarySearch(starts,actual);
            show(idx<0?-idx-2:idx,(first+partial*gridColumns())/Math.max(1f,total-count+gridColumns()));
        }

        final OverScroller inertia=new OverScroller(h);
        VelocityTracker velocity;
        float down;
        float range(){return Math.max(1,getHeight()-h.dp(24));}
        int section(float y){
            float t=Math.max(0,Math.min(1,(y-h.dp(12))/range()));
            return Math.round(t*Math.max(0,letters.size()-1));
        }
        void jump(int i){jump(i,false);}
        void jump(int i,boolean fromPad){
            if(i<0||i>=starts.size())return;
            int row=starts.get(i)/gridColumns()*gridColumns();
            int height=grid.getHeight()>0?grid.getHeight():panel.getHeight();
            // GridView ignores AbsListView's pixel offset on some releases. Anchor a complete
            // row above the requested one so the matching icons end up near the thumb.
            int pitch=h.dp(gridColumns()==4?94:80);
            int above=Math.max(0,Math.round((height*.62f-grid.getPaddingTop()-pitch*.5f)/pitch));
            int first=Math.max(0,row-above*gridColumns());
            if(fromPad){grid.landing=first;grid.requestLayout();}
            else grid.setSelection(first);
            if(i!=active)performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            show(i,0);
        }
        final Runnable coast=new Runnable(){
            public void run(){
                if(getVisibility()!=VISIBLE||letters.isEmpty()||!scrubbing)return;
                if(inertia.computeScrollOffset()){
                    int i=section(inertia.getCurrY());if(i!=active)jump(i);
                    postOnAnimation(this);
                }else stopScrub();
            }
        };
        void stopScrub(){
            removeCallbacks(coast);inertia.forceFinished(true);
            if(velocity!=null){velocity.recycle();velocity=null;}
            scrubbing=aiming=scrolling=false;removeCallbacks(hide);postDelayed(hide,350);
        }
        public boolean onTouchEvent(MotionEvent e){
            if(letters.isEmpty())return false;
            int a=e.getActionMasked();
            if(a==MotionEvent.ACTION_DOWN){
                stopScrub();removeCallbacks(hide);velocity=VelocityTracker.obtain();
                down=e.getY();scrubbing=true;active=-1;
                getParent().requestDisallowInterceptTouchEvent(true);
            }
            if(velocity!=null)velocity.addMovement(e);
            if(a==MotionEvent.ACTION_CANCEL||e.getPointerCount()>1){
                if(aiming)grid.finish(false);stopScrub();return true;
            }
            if(!scrubbing)return true;
            boolean left=h.prefs.getBoolean("leftRail",false);
            if(a==MotionEvent.ACTION_MOVE&&(left?e.getX()>getWidth()+h.dp(30):e.getX()<-h.dp(30)))aiming=true;
            if(aiming){
                grid.aim(getLeft()+e.getX()-grid.getLeft(),getTop()+e.getY()-grid.getTop());
                if(a==MotionEvent.ACTION_UP){stopScrub();grid.finish(true);}
                return true;
            }
            int i=section(e.getY());if(i!=active)jump(i);
            if(a==MotionEvent.ACTION_UP){
                velocity.computeCurrentVelocity(1000,h.dp(2200));int v=(int)velocity.getYVelocity();
                if(Math.abs(v)>h.dp(480)&&Math.abs(e.getY()-down)>h.dp(16)&&!h.prefs.getBoolean("calm",false)){
                    velocity.recycle();velocity=null;
                    inertia.fling(0,(int)e.getY(),0,(int)(v*.48f),0,0,0,getHeight());
                    postOnAnimation(coast);
                }else stopScrub();
            }
            return true;
        }
    }
    public int getCount(){return visible.size();}
    public Object getItem(int i){return visible.get(i);}
    public long getItemId(int i){return i;}
    android.animation.StateListAnimator pressAnimator(){
        android.animation.StateListAnimator animator=new android.animation.StateListAnimator();
        for(boolean pressed:new boolean[]{true,false}){
            float value=pressed?.91f:1;
            android.animation.ObjectAnimator scale=android.animation.ObjectAnimator.ofPropertyValuesHolder((Object)null,
                android.animation.PropertyValuesHolder.ofFloat("scaleX",value),
                android.animation.PropertyValuesHolder.ofFloat("scaleY",value));
            scale.setDuration(h.prefs.getBoolean("calm",false)?0:pressed?85:165);
            if(!pressed)scale.setInterpolator(new android.view.animation.OvershootInterpolator(.6f));
            animator.addState(pressed?new int[]{android.R.attr.state_pressed}:new int[0],scale);
        }
        return animator;
    }
    public View getView(int i,View row,ViewGroup parent){
        LinearLayout box=(LinearLayout)row;
        if(box==null || !Integer.valueOf(gridColumns()).equals(box.getTag())){
            box=h.stack(false);box.setTag(gridColumns());
            box.setStateListAnimator(pressAnimator());
            int size=h.dp(gridColumns()==4?54:47);
            box.setLayoutParams(new AbsListView.LayoutParams(-1,h.dp(gridColumns()==4?88:78)));
            box.addView(new ImageView(h),size,size);
            TextView title=h.label("",12);title.setPadding(h.dp(2),0,h.dp(2),0);title.setMaxLines(1);title.setEllipsize(TextUtils.TruncateAt.END);
            box.addView(title,-1,h.dp(32));
        }
        Entry a=visible.get(i);
        box.animate().cancel();
        box.setAlpha(index==null||index.highlight==null||index.letter(a).equals(index.highlight)?1:.38f);
        bind(a,(ImageView)box.getChildAt(0));((TextView)box.getChildAt(1)).setText(a.title);
        return box;
    }
}
