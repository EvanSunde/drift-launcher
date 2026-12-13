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
    final GridView grid;
    final List<Entry> visible=new ArrayList<>(),all=new ArrayList<>();
    static final ExecutorService worker=Executors.newSingleThreadExecutor();
    final TextView count, pinned, alpha, bubble, empty;
    final Index index;
    final LinearLayout bar;
    final View clear;
    boolean pinsOnly;
    static final class Entry {
        String title,key;
        ComponentName component;
        Bitmap icon;
    }
    Apps(Home home){
        h=home;
        View handle=new View(h);
        handle.setBackground(h.pill(0x55ffffff,3));
        h.drawer.addView(handle,h.dp(42),h.dp(4));
        LinearLayout top=h.stack(true);
        TextView title=h.label("All apps",29);
        title.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        title.setLetterSpacing(-.035f);
        top.addView(title,new LinearLayout.LayoutParams(0,-1,1));
        count=h.label("",13);top.addView(count,-2,-1);
        Glyph layout=new Glyph(h,"grid",Color.WHITE);

        View layoutButton=button(layout,"Change grid density",()->{
            int columns=gridColumns()==4?5:4;
            h.prefs.edit().putInt("columns",columns).apply();
            density();
        });
        top.addView(layoutButton,h.dp(48),h.dp(48));
        top.addView(button(new Glyph(h,"down",Color.WHITE),"Close drawer",()->h.settle(false,false)),h.dp(48),h.dp(48));
        h.drawer.addView(top,-1,h.dp(62));
        LinearLayout tabs=h.stack(true);
        pinned=h.label("Pinned",14);
        h.press(pinned,()->{pinsOnly=!pinsOnly;filter();gridTop();});
        tabs.addView(pinned,h.dp(98),h.dp(44));
        alpha=h.label("A – Z",14);
        h.press(alpha,()->{pinsOnly=false;queryClear();filter();gridTop();});
        tabs.addView(alpha,0,new LinearLayout.LayoutParams(h.dp(80),h.dp(44)));
        tabs.addView(new Space(h),new LinearLayout.LayoutParams(0,1,1));
        h.drawer.addView(tabs,-1,h.dp(48));
        FrameLayout panel=new FrameLayout(h);
        grid=new GridView(h);
        grid.setVerticalScrollBarEnabled(false);
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setSelector(h.pill(0x23ffffff,22));
        density();grid.setAdapter(this);
        grid.setOnItemClickListener((p,v,i,id)->launch(visible.get(i)));
        grid.setOnItemLongClickListener((p,v,i,id)->{menu(visible.get(i),v);return true;});
        FrameLayout.LayoutParams gp=new FrameLayout.LayoutParams(-1,-1);
        gp.rightMargin=h.dp(28);panel.addView(grid,gp);
        empty=h.label("Preparing apps…",16);panel.addView(empty,-1,-1);
        empty.setVisibility(View.VISIBLE);
        index=new Index();panel.addView(index,new FrameLayout.LayoutParams(h.dp(30),-1,Gravity.RIGHT));
        bubble=h.label("",30);bubble.setVisibility(View.INVISIBLE);
        FrameLayout.LayoutParams bp=new FrameLayout.LayoutParams(h.dp(68),h.dp(68),Gravity.RIGHT);
        bp.rightMargin=h.dp(36);panel.addView(bubble,bp);
        h.drawer.addView(panel,new LinearLayout.LayoutParams(-1,0,1));
        bar=h.stack(true);
        bar.setPadding(h.dp(16),0,h.dp(4),0);
        bar.addView(new Glyph(h,"search",0xff171522),h.dp(21),h.dp(21));
        query=new EditText(h);
        query.setHint("Search apps");query.setSingleLine();query.setPadding(h.dp(22),0,h.dp(16),0);
        query.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        query.setOnEditorActionListener((v,action,event)->{if(!visible.isEmpty())launch(visible.get(0));return true;});
        query.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){}
            public void afterTextChanged(Editable s){filter();}
        });
        query.setBackground(null);query.setPadding(h.dp(12),0,0,0);
        bar.addView(query,new LinearLayout.LayoutParams(0,-1,1));
        clear=button(new Glyph(h,"close",0xff171522),"Clear search",this::queryClear);
        clear.setVisibility(View.INVISIBLE);
        bar.addView(clear,h.dp(48),h.dp(48));
        h.drawer.addView(bar,-1,h.dp(56));
    }
    void queryClear(){query.setText("");}
    void gridTop(){grid.setSelection(0);}
    int gridColumns(){return h.prefs.getInt("columns",4);}
    void density(){
        int n=gridColumns();
        grid.setNumColumns(n);grid.setVerticalSpacing(h.dp(n==4?6:2));
        grid.setPadding(0,h.dp(12),0,h.dp(10));
        if(grid.getAdapter()!=null)grid.setAdapter(this);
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
                }catch(RuntimeException unavailable){
                    Drawable d=pm.getDefaultActivityIcon();
                    d.setBounds(0,0,side,side);d.draw(c);
                }
                a.icon.prepareToDraw();found.add(a);
            }
            found.sort((a,b)->a.title.compareToIgnoreCase(b.title));
            loaded=id;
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
        for(Entry a:pinsOnly?pins():all)if(a.title.toLowerCase(Locale.ROOT).contains(term))visible.add(a);
        if(!term.isEmpty() && h.prefs.getBoolean("learn",false)){
            Map<Entry,Integer> weights=new HashMap<>();
            for(Entry a:visible)weights.put(a,h.prefs.getInt(bucket(a),0));
            visible.sort((a,b)->Integer.compare(weights.get(b),weights.get(a)));
        }
        if(!term.isEmpty())visible.sort(Comparator.comparingInt(a->a.title.toLowerCase(Locale.ROOT).indexOf(term)));
        count.setText(String.valueOf(visible.size()));
        clear.setVisibility(term.isEmpty()?View.INVISIBLE:View.VISIBLE);
        pinned.setTextColor(pinsOnly?h.ink:Color.WHITE);
        pinned.setBackground(pinsOnly?h.pill(h.accent,24):null);
        alpha.setBackground(!pinsOnly&&term.isEmpty()?h.pill(h.accent,24):null);
        alpha.setTextColor(!pinsOnly&&term.isEmpty()?h.ink:Color.WHITE);
        empty.setText(pinsOnly&&term.isEmpty()?"Hold an app to pin it":"No matching apps");
        empty.setVisibility(visible.isEmpty()?View.VISIBLE:View.GONE);
        index.rebuild();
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
    void menu(Entry a,View anchor){
        List<Entry> list=pins();boolean pinned=list.contains(a);
        Studio.Sheet s=h.studio.new Sheet(a.title);
        ImageView logo=new ImageView(h);bind(a,logo);
        LinearLayout head=h.stack(true);
        View caption=s.body.getChildAt(0);s.body.removeView(caption);
        head.addView(logo,h.dp(40),h.dp(40));
        head.addView(caption,new LinearLayout.LayoutParams(0,-2,1));
        if(pinned)head.addView(button(new Glyph(h,"first",h.accent),"Move to first position",()->{
            s.dialog.dismiss();list.remove(a);list.add(0,a);save(list);dock();filter();
        }),h.dp(48),h.dp(48));
        s.body.addView(head,0,new LinearLayout.LayoutParams(-1,-2));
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
        s.row();
        s.tile(pinned?"remove":"pin",pinned?"Unpin":"Pin",()->{
            if(pinned)list.remove(a);
            else if(list.size()>=5){h.say("Remove a pin first. The dock holds five apps.");return;}
            else list.add(a);
            save(list);dock();filter();
        });
        s.tile("folder","Folder",()->{if(pinned)folder(a);else assign(a);});
        s.tile("info","Info",()->h.open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+a.component.getPackageName()))));
        s.present(anchor);
    }
    Set<String> members(Entry cover){
        return new HashSet<>(h.prefs.getStringSet("folder."+cover.key,Collections.emptySet()));
    }
    void assign(Entry a){
        Studio.Sheet s=h.studio.new Sheet("Choose a cover");
        s.note("Tap a dock icon below to add or remove "+a.title+". Swipe up on that icon at home to open its folder.");
        int i=0;
        for(Entry cover:pins()){
            if(i++%3==0)s.row();
            ImageView icon=new ImageView(h);bind(cover,icon);
            Set<String> set=members(cover);
            s.tile(icon,(set.contains(a.key)?"✓ ":"")+cover.title,()->{
                if(!set.add(a.key))set.remove(a.key);
                h.prefs.edit().putStringSet("folder."+cover.key,set).apply();
                dock();h.say(set.contains(a.key)?"Added to "+cover.title:"Removed from "+cover.title);
            });
        }
        if(i==0)s.note("Pin a dock app first.");
        s.show();
    }
    void folder(Entry cover){
        Studio.Sheet s=h.studio.new Sheet(cover.title);
        Set<String> set=members(cover);
        int i=0;
        for(Entry a:all)if(set.contains(a.key)){
            if(i++%3==0)s.row();
            ImageView icon=new ImageView(h);bind(a,icon);
            s.tile(icon,a.title,()->launch(a));
        }
        if(i==0)s.note("Choose apps to open by swiping up on this dock icon.");
        s.item("Edit folder",()->edit(cover));s.show();
    }
    void edit(Entry cover){
        Studio.Sheet s=h.studio.new Sheet("Edit "+cover.title);
        Set<String> set=members(cover);
        ListView choices=new ListView(h);
        List<Entry> options=new ArrayList<>(all);
        options.remove(cover);
        List<String> titles=new ArrayList<>();
        for(Entry a:options)titles.add(a.title);
        choices.setChoiceMode(ListView.CHOICE_MODE_MULTIPLE);
        choices.setAdapter(new ArrayAdapter<>(s.dialog.getContext(),android.R.layout.simple_list_item_multiple_choice,titles));
        for(int i=0;i<options.size();i++)choices.setItemChecked(i,set.contains(options.get(i).key));
        choices.setOnTouchListener((v,e)->{v.getParent().requestDisallowInterceptTouchEvent(true);return false;});
        s.body.addView(choices,-1,h.dp(300));
        s.item("Save folder",()->{
            set.clear();
            for(int i=0;i<options.size();i++)if(choices.isItemChecked(i))set.add(options.get(i).key);
            h.prefs.edit().putStringSet("folder."+cover.key,set).apply();dock();
        });
        s.show();
    }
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
            icon.setPadding(h.dp(5),h.dp(4),h.dp(5),h.dp(4));
            icon.setContentDescription(a.title);bind(a,icon);
            h.press(icon,()->launch(a));h.hold(icon,()->menu(a,icon));
            FrameLayout cell=new FrameLayout(h);cell.setTag(a.icon);
            cell.addView(icon,new FrameLayout.LayoutParams(-1,h.dp(55),Gravity.CENTER));
            if(!members(a).isEmpty()){
                icon.setContentDescription(a.title+", swipe up for folder");
                View marker=new View(h);marker.setBackground(h.pill(0xcdffffff,3));
                FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(h.dp(14),h.dp(3),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
                lp.bottomMargin=h.dp(2);cell.addView(marker,lp);
            }
            h.dock.addView(cell,new LinearLayout.LayoutParams(0,h.dp(70),1));
        }
        if(h.dock.getChildCount()==0){
            TextView t=h.label("Hold an app to pin it here",15);
            h.press(t,()->h.settle(true,false));h.dock.addView(t,-1,-1);
        }
    }
    void bind(Entry a,ImageView v){
        if(v.getTag()!=a.icon){
            v.setImageBitmap(a.icon);
            v.setTag(a.icon);
        }
    }
    final class Index extends View {
        final List<String> letters=new ArrayList<>();
        final List<Integer> starts=new ArrayList<>();
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        int active=-1;
        Index(){super(h);paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(h.dp(11));}
        void rebuild(){
            starts.clear();letters.clear();
            if(query.length()==0 && !pinsOnly)for(int i=0;i<visible.size();i++){
                String name=visible.get(i).title;
                char ch=name.isEmpty()?'#':Character.toUpperCase(name.charAt(0));
                String l=ch>='A'&&ch<='Z'?String.valueOf(ch):"#";
                if(!letters.contains(l)){letters.add(l);starts.add(i);}
            }
            setVisibility(letters.size()>1?VISIBLE:GONE);invalidate();
        }
        public void onDraw(Canvas c){
            float step=getHeight()/(float)Math.max(1,letters.size());
            int skip=Math.max(1,(int)Math.ceil(h.dp(12)/Math.max(1,step)));
            for(int i=0;i<letters.size();i++){
                if(i%skip!=0 && active!=i)continue;
                paint.setColor(active==i?h.accent:0xbaffffff);
                c.drawText(letters.get(i),getWidth()/2f,(i+.5f)*step+h.dp(4),paint);
            }
        }
        public boolean onTouchEvent(MotionEvent e){
            if(letters.isEmpty())return false;
            if(e.getActionMasked()==MotionEvent.ACTION_CANCEL||e.getActionMasked()==MotionEvent.ACTION_UP){
                active=-1;invalidate();bubble.animate().alpha(0).scaleX(.6f).scaleY(.6f).setDuration(135).start();return true;
            }
            int i=Math.max(0,Math.min(letters.size()-1,(int)(letters.size()*e.getY()/getHeight())));
            if(i!=active){
                active=i;invalidate();grid.setSelection(starts.get(i));
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                bubble.setText(letters.get(i));bubble.setTextColor(h.ink);bubble.setBackground(h.pill(h.accent,34));
                bubble.setVisibility(VISIBLE);bubble.animate().alpha(1).scaleX(1).scaleY(1).setDuration(85).start();
            }
            bubble.setTranslationY(Math.max(0,Math.min(getHeight()-bubble.getHeight(),e.getY()-bubble.getHeight()/2f)));
            return true;
        }
    }
    public int getCount(){return visible.size();}
    public Object getItem(int i){return visible.get(i);}
    public long getItemId(int i){return i;}
    public View getView(int i,View row,ViewGroup parent){
        LinearLayout box=(LinearLayout)row;
        if(box==null || !Integer.valueOf(gridColumns()).equals(box.getTag())){
            box=h.stack(false);box.setTag(gridColumns());
            int size=h.dp(gridColumns()==4?48:40);
            box.setLayoutParams(new AbsListView.LayoutParams(-1,h.dp(gridColumns()==4?88:78)));
            box.addView(new ImageView(h),size,size);
            TextView title=h.label("",12);title.setPadding(2,0,2,0);title.setMaxLines(1);title.setEllipsize(TextUtils.TruncateAt.END);
            box.addView(title,-1,h.dp(32));
        }
        Entry a=visible.get(i);
        bind(a,(ImageView)box.getChildAt(0));((TextView)box.getChildAt(1)).setText(a.title);
        return box;
    }
}
