package dev.drift.home;
import android.content.*;
import android.text.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.*;

final class Folders {
    final Home h;
    Folders(Home home){h=home;}
    String name(Apps.Entry a){return h.prefs.getString("name."+a.key,a.title);}
    int group(Apps.Entry a){return h.prefs.getInt("autoGroup."+a.key,-1);}
    Set<String> members(Apps.Entry cover){
        Set<String> keys=new HashSet<>(h.prefs.getStringSet("folder."+cover.key,Collections.emptySet()));
        int category=group(cover);
        if(category>=0&&category<h.apps.categories.members.size())
            for(Apps.Entry a:h.apps.categories.members.get(category))if(!a.key.equals(cover.key))keys.add(a.key);
        return keys;
    }
    void manage(){
        Studio.Sheet s=h.studio.new Sheet("Dock folders");
        int i=0;
        for(Apps.Entry a:h.apps.pins()){
            if(i++%3==0)s.row();
            ImageView icon=new ImageView(h);h.apps.bind(a,icon);
            s.tile(icon,name(a)+" · "+members(a).size(),()->open(a));
        }
        if(i==0)s.line("plus","Choose dock apps",()->choose(null));
        s.note("Swipe up on a cover to open its folder. Tap it to launch the app.");
        s.show();
    }
    void open(Apps.Entry cover){
        Studio.Sheet s=h.studio.new Sheet(name(cover));
        Set<String> keys=members(cover);
        List<Apps.Entry> list=new ArrayList<>();
        for(Apps.Entry a:h.apps.all)if(keys.contains(a.key))list.add(a);
        int cols=h.prefs.getInt("cols."+cover.key,3);
        if(h.prefs.getBoolean("recent."+cover.key,false)&&h.prefs.getBoolean("learn",false))
            list.sort((a,b)->Long.compare(h.prefs.getLong("lastUsed."+b.key,0),h.prefs.getLong("lastUsed."+a.key,0)));
        if(!list.isEmpty()){
            GridView grid=grid(list,cols,null);
            grid.setOnItemClickListener((p,v,i,id)->{s.dialog.dismiss();h.apps.launch(list.get(i));});
            grid.setOnItemLongClickListener((p,v,i,id)->{s.dialog.dismiss();h.apps.menu(list.get(i),h.chip);return true;});
            s.body.addView(grid,-1,h.dp(Math.min(4,(list.size()+cols-1)/cols)*78));
        }
        s.row();
        s.tile("plus","Choose",()->choose(cover));
        s.tile("spark",group(cover)<0?"Smart":Categories.names[group(cover)],()->smart(cover));
        s.tile("settings","Options",()->options(cover));
        s.show();
    }
    void smart(Apps.Entry cover){
        Studio.Sheet s=h.studio.new Sheet("Include a category");
        int i=0;
        for(int group:h.apps.categories.groups){
            if(i++%3==0)s.row();
            ImageView icon=new ImageView(h);h.apps.bind(h.apps.categories.members.get(group).get(0),icon);
            s.tile(icon,Categories.names[group],()->setGroup(cover,group));
        }
        s.line("remove","Manual only",()->setGroup(cover,-1));
        s.show();
    }
    void setGroup(Apps.Entry cover,int id){
        h.prefs.edit().putInt("autoGroup."+cover.key,id).apply();h.apps.dock();open(cover);
    }
    void options(Apps.Entry cover){
        Studio.Sheet s=h.studio.new Sheet("Folder options");
        EditText title=new EditText(h);title.setText(name(cover));title.setSelectAllOnFocus(true);title.setSingleLine(true);
        title.setTextColor(Color.WHITE);title.setBackground(h.pill(0x1affffff,15));title.setPadding(h.dp(12),0,h.dp(12),0);
        s.body.addView(title,-1,h.dp(50));
        int cols=h.prefs.getInt("cols."+cover.key,3);
        boolean recent=h.prefs.getBoolean("recent."+cover.key,false);
        s.row();
        s.tile("grid",cols+" columns",()->{
            h.prefs.edit().putInt("cols."+cover.key,cols==3?4:3).apply();options(cover);
        });
        if(h.prefs.getBoolean("learn",false))s.tile("clock",recent?"Recent":"A–Z",()->{
            h.prefs.edit().putBoolean("recent."+cover.key,!recent).apply();options(cover);
        });
        s.tile("check","Save",()->{
            String label=title.getText().toString().trim();
            h.prefs.edit().putString("name."+cover.key,label.isEmpty()?cover.title:label).apply();open(cover);
        });
        s.line("remove","Empty folder",()->{
            Studio.Sheet ask=h.studio.new Sheet("Empty "+name(cover)+"?");
            ask.line("remove","Remove all links",()->{
                h.prefs.edit().remove("folder."+cover.key).remove("autoGroup."+cover.key).apply();h.apps.dock();
            });ask.show();
        });
        s.show();
    }
    GridView grid(List<Apps.Entry> items,int columns,Set<String> chosen){
        GridView grid=new GridView(h);grid.setNumColumns(columns);grid.setVerticalScrollBarEnabled(false);
        grid.setSelector(h.pill(0x24ffffff,16));
        grid.setAdapter(new BaseAdapter(){
            public int getCount(){return items.size();}
            public Object getItem(int i){return items.get(i);}
            public long getItemId(int i){return i;}
            public View getView(int i,View v,ViewGroup parent){
                LinearLayout cell=(LinearLayout)v;
                if(cell==null){
                    cell=h.stack(false);cell.setLayoutParams(new AbsListView.LayoutParams(-1,h.dp(78)));
                    cell.addView(new ImageView(h),h.dp(38),h.dp(38));
                    TextView text=h.label("",12);text.setMaxLines(1);text.setEllipsize(TextUtils.TruncateAt.END);
                    cell.addView(text,-1,h.dp(24));
                }
                Apps.Entry e=items.get(i);h.apps.bind(e,(ImageView)cell.getChildAt(0));
                boolean on=chosen!=null&&chosen.contains(e.key);
                ((TextView)cell.getChildAt(1)).setText((on?"✓ ":"")+e.title);
                cell.setBackground(on?h.pill(Glass.alpha(h.accent,67),18):null);
                return cell;
            }
        });
        grid.setOnTouchListener((v,e)->{v.getParent().requestDisallowInterceptTouchEvent(true);return false;});return grid;
    }
    void choose(Apps.Entry cover){
        boolean dock=cover==null;
        Studio.Sheet s=h.studio.new Sheet(dock?"Dock":"Manual apps");
        LinkedHashSet<String> chosen=new LinkedHashSet<>();
        if(dock){for(Apps.Entry e:h.apps.pins())chosen.add(e.key);}
        else chosen.addAll(h.prefs.getStringSet("folder."+cover.key,Collections.emptySet()));
        List<Apps.Entry> items=new ArrayList<>(h.apps.all);items.remove(cover);
        GridView g=grid(items,4,chosen);
        g.setOnItemClickListener((grid,cell,index,id)->{
            String k=items.get(index).key;
            if(!chosen.remove(k)){
                if(dock&&chosen.size()>=5){h.say("Unselect a dock app first");return;}
                chosen.add(k);
            }
            cell.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            ((BaseAdapter)g.getAdapter()).notifyDataSetChanged();
        });
        s.body.addView(g,-1,Math.min(h.dp(390),h.root.getHeight()/2));
        s.row();s.tile("close","Cancel",()->{});
        s.tile("check","Save",()->{
            if(dock){
                List<Apps.Entry> order=new ArrayList<>();
                for(String k:chosen)for(Apps.Entry a:items)if(k.equals(a.key))order.add(a);
                h.apps.save(order);
            }else h.prefs.edit().putStringSet("folder."+cover.key,chosen).apply();
            h.apps.dock();h.deck.refresh();
            if(!dock)open(cover);
        });s.show();
    }
}
