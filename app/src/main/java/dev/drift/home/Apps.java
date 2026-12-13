package dev.drift.home;

import android.content.*;
import android.content.pm.LauncherApps.ShortcutQuery;
import android.content.pm.*;
import android.graphics.drawable.*;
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
    final GridView grid;
    final List<Entry> visible=new ArrayList<>(),all=new ArrayList<>();
    static final ExecutorService worker=Executors.newSingleThreadExecutor();
    final android.util.LruCache<String,Drawable.ConstantState> icons=new android.util.LruCache<>(64);
    static final class Entry {
        String title,key;
        ComponentName component;
        ResolveInfo info;
    }
    Apps(Home home){
        h=home;
        TextView close=h.label("⌄     All apps     ·     Back to home",15);
        h.press(close,()->h.settle(false,false));h.drawer.addView(close,-1,h.dp(52));
        close.setOnTouchListener(new View.OnTouchListener(){
            float start;
            public boolean onTouch(View v,MotionEvent e){
                if(e.getActionMasked()==MotionEvent.ACTION_DOWN){
                    if(h.slide!=null)h.slide.cancel();
                    start=e.getRawY();
                }
                float dy=e.getRawY()-start;
                if(e.getActionMasked()==MotionEvent.ACTION_MOVE)
                    h.position(1-dy/(h.root.getHeight()*.56f));
                if(e.getActionMasked()==MotionEvent.ACTION_UP)
                    h.settle(dy>h.dp(8)&&h.progress>.72f,false);
                if(e.getActionMasked()==MotionEvent.ACTION_CANCEL)h.settle(true,false);
                return true;
            }
        });
        grid=new GridView(h);
        grid.setNumColumns(4);grid.setVerticalSpacing(h.dp(6));grid.setAdapter(this);
        grid.setOnItemClickListener((p,v,i,id)->launch(visible.get(i)));
        grid.setOnItemLongClickListener((p,v,i,id)->{menu(visible.get(i));return true;});
        h.drawer.addView(grid,new LinearLayout.LayoutParams(-1,0,1));
        query=new EditText(h);
        query.setHint("Search apps");query.setSingleLine();query.setPadding(h.dp(22),0,h.dp(16),0);
        query.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        query.setOnEditorActionListener((v,action,event)->{if(!visible.isEmpty())launch(visible.get(0));return true;});
        query.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){}
            public void afterTextChanged(Editable s){filter();}
        });
        h.drawer.addView(query,-1,h.dp(56));
    }
    void refresh(){
        worker.execute(()->{
            PackageManager pm=h.getPackageManager();
            List<Entry> found=new ArrayList<>();
            for(ResolveInfo info:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){
                if(h.getPackageName().equals(info.activityInfo.packageName))continue;
                Entry a=new Entry();a.info=info;a.title=info.loadLabel(pm).toString();
                a.component=new ComponentName(info.activityInfo.packageName,info.activityInfo.name);
                a.key=a.component.flattenToString();found.add(a);
            }
            found.sort((a,b)->a.title.compareToIgnoreCase(b.title));
            h.main.post(()->{
                if(h.isDestroyed())return;
                all.clear();all.addAll(found);filter();dock();
            });
        });
    }
    String bucket(Entry a){
        return "rank."+(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)/6)+"."+a.key;
    }
    void filter(){
        String term=query.getText().toString().trim().toLowerCase(Locale.ROOT);
        visible.clear();
        for(Entry a:all)if(a.title.toLowerCase(Locale.ROOT).contains(term))visible.add(a);
        if(!term.isEmpty() && h.prefs.getBoolean("learn",false)){
            Map<Entry,Integer> weights=new HashMap<>();
            for(Entry a:visible)weights.put(a,h.prefs.getInt(bucket(a),0));
            visible.sort((a,b)->Integer.compare(weights.get(b),weights.get(a)));
        }
        if(!term.isEmpty())visible.sort(Comparator.comparingInt(a->a.title.toLowerCase(Locale.ROOT).indexOf(term)));
        notifyDataSetChanged();
    }
    void launch(Entry a){
        if(h.prefs.getBoolean("learn",false)){
            String key=bucket(a);
            h.prefs.edit().putInt(key,h.prefs.getInt(key,0)+1).apply();
        }
        h.open(Intent.makeMainActivity(a.component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
        h.settle(false,false);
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
    }
    void menu(Entry a){
        List<Entry> list=pins();boolean pinned=list.contains(a);
        Studio.Sheet s=h.studio.new Sheet(a.title);
        LauncherApps service=h.getSystemService(LauncherApps.class);
        try{
            if(service.hasShortcutHostPermission()){
                ShortcutQuery request=new ShortcutQuery().setActivity(a.component)
                        .setPackage(a.component.getPackageName())
                        .setQueryFlags(ShortcutQuery.FLAG_MATCH_DYNAMIC|ShortcutQuery.FLAG_MATCH_MANIFEST);
                List<ShortcutInfo> shortcuts=service.getShortcuts(request,android.os.Process.myUserHandle());
                if(shortcuts!=null)for(ShortcutInfo shortcut:shortcuts.subList(0,Math.min(4,shortcuts.size()))){
                    s.item("↗   "+shortcut.getShortLabel(),()->{
                        try{service.startShortcut(shortcut,null,null);}
                        catch(RuntimeException e){h.say("Shortcut unavailable");}
                    });
                }
            }
        }catch(RuntimeException ignored){}
        s.item(pinned?"Remove from dock":"Pin to dock",()->{
            if(pinned)list.remove(a);
            else if(list.size()>=5){h.say("Remove a pin first. The dock holds five apps.");return;}
            else list.add(a);
            save(list);dock();
        });
        if(pinned)s.item("Move to first position",()->{list.remove(a);list.add(0,a);save(list);dock();});
        s.item("App info",()->h.open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+a.component.getPackageName()))));
        s.item("Open "+a.title,()->launch(a));s.show();
    }
    void dock(){
        h.dock.removeAllViews();
        for(Entry a:pins()){
            ImageView icon=new ImageView(h);
            icon.setPadding(h.dp(5),h.dp(4),h.dp(5),h.dp(4));
            icon.setContentDescription(a.title);bind(a,icon);
            h.press(icon,()->launch(a));h.hold(icon,()->menu(a));
            h.dock.addView(icon,new LinearLayout.LayoutParams(0,h.dp(55),1));
        }
        if(h.dock.getChildCount()==0){
            TextView t=h.label("Hold an app to pin it here",15);
            h.press(t,()->h.settle(true,false));h.dock.addView(t,-1,-1);
        }
    }
    void bind(Entry a,ImageView v){
        v.setTag(a.key);
        Drawable.ConstantState cached=icons.get(a.key);
        if(cached!=null){v.setImageDrawable(cached.newDrawable(h.getResources()));return;}
        v.setImageDrawable(null);
        worker.execute(()->{
            Drawable d=a.info.loadIcon(h.getPackageManager());
            if(d!=null && d.getConstantState()!=null)icons.put(a.key,d.getConstantState());
            h.main.post(()->{if(a.key.equals(v.getTag()))v.setImageDrawable(d);});
        });
    }
    public int getCount(){return visible.size();}
    public Object getItem(int i){return visible.get(i);}
    public long getItemId(int i){return i;}
    public View getView(int i,View row,ViewGroup parent){
        LinearLayout box=(LinearLayout)row;
        if(box==null){
            box=h.stack(false);
            box.setLayoutParams(new AbsListView.LayoutParams(-1,h.dp(92)));
            box.addView(new ImageView(h),h.dp(48),h.dp(48));
            TextView title=h.label("",12);title.setSingleLine();title.setEllipsize(TextUtils.TruncateAt.END);
            box.addView(title,-1,h.dp(32));
        }
        Entry a=visible.get(i);
        bind(a,(ImageView)box.getChildAt(0));((TextView)box.getChildAt(1)).setText(a.title);
        return box;
    }
}
