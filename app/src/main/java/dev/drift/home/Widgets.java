package dev.drift.home;

import android.app.Activity;
import android.appwidget.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Only IDs allocated by this host are ever passed back to the widget manager. */
final class Widgets {
    static final int PICK=101, CONFIG=102;
    final Home h;
    final AppWidgetHost host;
    final AppWidgetManager manager;
    final LinearLayout slot;
    final ArrayList<Integer> ids=new ArrayList<>();
    int selected;
    Widgets(Home h){
        this.h=h;
        host=new AppWidgetHost(h,88);
        manager=AppWidgetManager.getInstance(h);
        slot=h.stack(false);
        slot.setVisibility(View.GONE);
        h.base.addView(slot,-1,-2);
        for(String id:h.prefs.getString("widgets","").split(",")){
            if(!id.isEmpty())ids.add(Integer.parseInt(id));
        }
        selected=Math.min(h.prefs.getInt("widgetPage",0),Math.max(0,ids.size()-1));
    }
    void start(){
        try{host.startListening();render();}
        catch(RuntimeException unavailable){slot.setVisibility(View.GONE);}
    }
    void stop(){
        try{host.stopListening();}catch(RuntimeException ignored){}
    }
    void save(){
        h.prefs.edit().putString("widgets",android.text.TextUtils.join(",",ids))
            .putInt("widgetPage",selected).apply();
        render();
    }
    void add(){
        Studio.Sheet sheet=h.studio.new Sheet("Add widget");
        List<AppWidgetProviderInfo> entries=new ArrayList<>();
        for(AppWidgetProviderInfo info:manager.getInstalledProviders()){
            if((info.widgetCategory & AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN)!=0)
                entries.add(info);
        }
        if(entries.isEmpty()){h.say("No home widgets available");return;}
        android.content.pm.PackageManager pm=h.getPackageManager();
        Map<AppWidgetProviderInfo,String> names=new HashMap<>();
        for(AppWidgetProviderInfo info:entries)names.put(info,String.valueOf(info.loadLabel(pm)));
        entries.sort((a,b)->names.get(a).compareToIgnoreCase(names.get(b)));
        ListView list=new ListView(h);
        list.setAdapter(new BaseAdapter(){
            public int getCount(){return entries.size();}
            public Object getItem(int i){return entries.get(i);}
            public long getItemId(int i){return i;}
            public View getView(int i,View recycled,ViewGroup parent){
                LinearLayout row=h.stack(true);
                AppWidgetProviderInfo info=entries.get(i);
                ImageView icon=new ImageView(h);
                icon.setImageDrawable(info.loadIcon(h,0));
                row.addView(icon,h.dp(36),h.dp(36));
                TextView title=h.label(names.get(info),16);
                title.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
                row.addView(title,new LinearLayout.LayoutParams(0,h.dp(62),1));
                return row;
            }
        });
        list.setOnTouchListener((v,e)->{v.getParent().requestDisallowInterceptTouchEvent(true);return false;});
        list.setOnItemClickListener((p,v,i,id)->{sheet.dialog.dismiss();bind(entries.get(i));});
        sheet.body.addView(list,-1,Math.min(h.dp(430),h.root.getHeight()/2));sheet.show();
    }
    void bind(AppWidgetProviderInfo info){
        try{
            cancel();
            int id=host.allocateAppWidgetId();
            h.prefs.edit().putInt("pendingWidget",id).apply();
            if(manager.bindAppWidgetIdIfAllowed(id,info.provider))result(PICK,Activity.RESULT_OK);
            else h.startActivityForResult(new Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER,info.provider),PICK);
        }catch(RuntimeException e){cancel();h.say("Android could not add this widget");}
    }
    void cancel(){
        int id=h.prefs.getInt("pendingWidget",-1);
        if(id!=-1)try{host.deleteAppWidgetId(id);}catch(RuntimeException ignored){}
        h.prefs.edit().remove("pendingWidget").apply();
    }
    void result(int req,int result){
        int id=h.prefs.getInt("pendingWidget",-1);
        if(id==-1)return;
        if(result!=Activity.RESULT_OK){cancel();return;}
        try{
            AppWidgetProviderInfo provider=manager.getAppWidgetInfo(id);
            if(provider==null){cancel();return;}
            if(req==PICK && provider.configure!=null){
                host.startAppWidgetConfigureActivityForResult(h,id,0,CONFIG,null);
                return;
            }
            h.prefs.edit().remove("pendingWidget").apply();
            ids.add(id);selected=ids.size()-1;save();
        }catch(RuntimeException e){cancel();h.say("Could not configure this widget");}
    }
    void render(){
        slot.removeAllViews();
        slot.setVisibility(ids.isEmpty()?View.GONE:View.VISIBLE);
        if(ids.isEmpty())return;
        int id=ids.get(selected);
        int height=Math.max(64,Math.min(h.prefs.getInt("widgetHeight",132),
                h.getResources().getConfiguration().screenHeightDp-490-(h.player.slot.getVisibility()==View.VISIBLE?72:0)));
        try{
            AppWidgetProviderInfo info=manager.getAppWidgetInfo(id);
            if(info==null)throw new IllegalStateException();
            AppWidgetHostView view=host.createView(h,id,info);
            int w=Math.max(100,h.getResources().getConfiguration().screenWidthDp-38);
            view.updateAppWidgetSize(null,w,height,w,height);
            slot.addView(view,-1,h.dp(height));
        }catch(RuntimeException e){slot.addView(h.label("Widget unavailable",14),-1,h.dp(50));}
        TextView page=h.label(ids.size()>1?(selected+1)+" / "+ids.size()+"    ›":"Widget options",12);
        page.setBackground(h.pill(0x67000000,24));
        h.press(page,()->{
            if(ids.size()==1)edit();
            else{selected=(selected+1)%ids.size();save();}
        });
        h.hold(page,this::edit);
        slot.addView(page,h.dp(120),h.dp(44));
    }
    void edit(){
        Studio.Sheet s=h.studio.new Sheet("Widget stack");
        if(ids.isEmpty())s.note("Choose a widget from Android. Add more to cycle through them in the same space.");
        else s.note("Tap the counter to switch widgets. Hold it to edit the stack.");
        s.row();
        s.tile("grid","Add",this::add);
        if(!ids.isEmpty()){
            s.tile("settings","Resize",()->{
                int old=h.prefs.getInt("widgetHeight",132);
                h.prefs.edit().putInt("widgetHeight",old==132?204:old==204?84:132).apply();
                render();
            });
            s.tile("remove","Remove",()->{
                host.deleteAppWidgetId(ids.remove(selected));
                selected=0;save();
            });
        }
        s.show();
    }
}
