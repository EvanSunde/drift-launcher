package dev.drift.home;

import android.app.Activity;
import android.graphics.Color;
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
        try{if(!ids.isEmpty()){host.startListening();if(slot.getChildCount()==0)render();}}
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
            if(ids.isEmpty())host.startListening();
            ids.add(id);selected=ids.size()-1;save();
        }catch(RuntimeException e){cancel();h.say("Could not configure this widget");}
    }
    final Map<Integer,View> mounted=new HashMap<>();
    int height(int id){
        return Math.max(64,Math.min(h.prefs.getInt("widgetHeight."+id,h.prefs.getInt("widgetHeight",132)),
                h.getResources().getConfiguration().screenHeightDp-490));
    }
    View obtain(int id){
        View cached=mounted.get(id);
        if(cached!=null){
            if(cached.getParent() instanceof ViewGroup)((ViewGroup)cached.getParent()).removeView(cached);
            return cached;
        }
        try{
            AppWidgetProviderInfo info=manager.getAppWidgetInfo(id);
            if(info==null)throw new IllegalStateException();
            AppWidgetHostView view=host.createView(h,id,info);
            int w=Math.max(100,h.getResources().getConfiguration().screenWidthDp-38);
            int height=height(id);
            view.updateAppWidgetSize(null,w,height,w,height);
            mounted.put(id,view);return view;
        }catch(RuntimeException e){return h.label("Widget unavailable",14);}
    }
    void render(){
        mounted.keySet().retainAll(ids);
        if(h.shelf!=null&&h.shelf.built){h.shelf.build();h.deck.refresh();return;}
        slot.removeAllViews();
        slot.setVisibility(ids.isEmpty()?View.GONE:View.VISIBLE);
        if(ids.isEmpty()){h.deck.refresh();return;}
        int id=ids.get(selected);
        slot.addView(obtain(id),-1,h.dp(height(id)));
        TextView page=h.label(ids.size()>1?(selected+1)+" / "+ids.size()+"    ›":"Manage",12);
        page.setShadowLayer(h.dp(6),0,1,Color.BLACK);
        h.press(page,()->{
            if(ids.size()==1)edit();
            else{selected=(selected+1)%ids.size();save();}
        });
        h.hold(page,this::edit);
        slot.addView(page,h.dp(120),h.dp(44));h.deck.refresh();
    }
    void edit(){
        Studio.Sheet s=h.studio.new Sheet("Widgets");
        if(ids.isEmpty())s.note("Add a widget to the home stack.");
        else{
            int i=0;
            for(int id:ids){
                int index=i++;
                AppWidgetProviderInfo info=manager.getAppWidgetInfo(id);
                String label=info==null?"Unavailable":String.valueOf(info.loadLabel(h.getPackageManager()));
                LinearLayout row=h.stack(true);
                if(info!=null){
                    ImageView icon=new ImageView(h);icon.setImageDrawable(info.loadIcon(h,0));
                    row.addView(icon,h.dp(30),h.dp(30));
                }
                TextView title=h.label(label,14);title.setMaxLines(1);
                title.setEllipsize(android.text.TextUtils.TruncateAt.END);title.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
                if(index==selected)title.setTextColor(h.accent);
                h.press(title,()->{s.dialog.dismiss();selected=index;save();h.deck.page="Widgets";h.deck.manualUntil=android.os.SystemClock.elapsedRealtime()+120000;h.deck.refresh();});
                row.addView(title,new LinearLayout.LayoutParams(0,-1,1));
                if(index>0)row.addView(h.apps.button(new Glyph(h,"first",h.accent),"Move to front",()->{
                    s.dialog.dismiss();ids.remove(index);ids.add(0,id);selected=0;save();edit();
                }),h.dp(44),h.dp(48));
                row.addView(h.apps.button(new Glyph(h,"settings",h.accent),"Resize widget",()->{
                    s.dialog.dismiss();resize(index,label);
                }),h.dp(44),h.dp(48));
                row.addView(h.apps.button(new Glyph(h,"close",Color.WHITE),"Remove widget",()->{
                    s.dialog.dismiss();
                    Studio.Sheet ask=h.studio.new Sheet("Remove "+label+"?");
                    ask.line("remove","Remove from stack",()->{
                        host.deleteAppWidgetId(ids.remove(index));h.prefs.edit().remove("widgetHeight."+id).apply();
                        selected=Math.max(0,Math.min(selected-(index<selected?1:0),ids.size()-1));save();
                    });ask.show();
                }),h.dp(44),h.dp(48));
                s.body.addView(row,-1,h.dp(58));
            }
        }
        s.row();s.tile("plus","Add widget",this::add);s.tile("stack","Stack",h.deck::settings);
        s.show();
    }
    void resize(int index,String label){
        Studio.Sheet s=h.studio.new Sheet(label);
        int id=ids.get(index);
        int max=Math.max(64,h.getResources().getConfiguration().screenHeightDp-490);
        SeekBar bar=new SeekBar(h);bar.setMax(max-64);
        bar.setProgress(Math.min(max,h.prefs.getInt("widgetHeight."+id,h.prefs.getInt("widgetHeight",132)))-64);
        TextView value=h.label((bar.getProgress()+64)+" dp",14);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar v,int size,boolean user){value.setText((size+64)+" dp");}
            public void onStartTrackingTouch(SeekBar v){}
            public void onStopTrackingTouch(SeekBar v){}
        });
        s.body.addView(bar,-1,h.dp(48));s.body.addView(value,-1,h.dp(26));
        s.row();s.tile("close","Cancel",()->{});
        s.tile("check","Apply",()->{
            mounted.remove(id);h.prefs.edit().putInt("widgetHeight."+id,bar.getProgress()+64).apply();selected=index;save();
        });s.show();
    }
}
