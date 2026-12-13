package dev.drift.home;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.provider.*;
import android.view.*;
import android.widget.*;
import java.util.*;

final class Studio {
    final Home h;
    Studio(Home home){h=home;}
    final class Sheet {
        Dialog dialog=new Dialog(h);
        LinearLayout body=h.stack(false);
        Sheet(String heading){
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            ScrollView scroll=new ScrollView(h);
            scroll.addView(body);
            body.setPadding(h.dp(18),h.dp(12),h.dp(18),h.dp(28));
            body.setBackground(h.pill(h.ink,28));
            TextView title=h.label(heading,25);
            title.setTextColor(h.accent);title.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            title.setPadding(h.dp(12),h.dp(12),0,h.dp(12));
            body.addView(title,-1,-2);
            dialog.setContentView(scroll);
            Window w=dialog.getWindow();w.setGravity(Gravity.BOTTOM);
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setDimAmount(.38f);
            dialog.setCanceledOnTouchOutside(true);
        }
        void note(String text){
            TextView t=h.label(text,14);t.setTextColor(0xcfffffff);t.setGravity(Gravity.START);
            t.setPadding(h.dp(12),h.dp(6),h.dp(10),h.dp(14));body.addView(t,-1,-2);
        }
        void item(String text,Runnable run){
            TextView t=h.label(text,16);t.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            t.setBackground(h.pill(0x13ffffff,18));t.setMinHeight(h.dp(52));
            t.setPadding(h.dp(18),h.dp(10),h.dp(12),h.dp(10));
            h.press(t,()->{dialog.dismiss();run.run();});
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=h.dp(6);
            body.addView(t,p);
        }
        LinearLayout actions;
        void row(){
            actions=h.stack(true);
            body.addView(actions,-1,-2);
        }
        void tile(String kind,String caption,Runnable run){
            tile(new Glyph(h,kind,h.accent),caption,run);
        }
        void tile(View icon,String caption,Runnable run){
            LinearLayout tile=h.stack(false);
            tile.setBackground(h.pill(0x16ffffff,21));
            int side=h.dp(icon instanceof Glyph?25:38);
            tile.addView(icon,side,side);
            TextView name=h.label(caption,13);name.setMaxLines(1);name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            name.setPadding(2,h.dp(5),2,0);
            tile.addView(name,-1,-2);
            h.press(tile,()->{dialog.dismiss();run.run();});
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,h.dp(84),1);
            lp.setMargins(h.dp(3),h.dp(3),h.dp(3),h.dp(3));
            actions.addView(tile,lp);
        }
        void show(){present(null);}
        void present(View anchor){
            Window w=dialog.getWindow();
            w.setWindowAnimations(0);
            int width=Math.min(h.root.getWidth()-h.dp(20),h.dp(anchor==null?480:344));
            if(width<=0)width=h.dp(330);
            if(anchor!=null){
                int[] pos=new int[2];anchor.getLocationInWindow(pos);
                int mid=pos[1]+anchor.getHeight()/2;
                boolean above=mid>h.root.getHeight()/2;
                w.setGravity((above?Gravity.BOTTOM:Gravity.TOP)|Gravity.LEFT);
                WindowManager.LayoutParams lp=w.getAttributes();
                lp.x=Math.max(h.dp(10),Math.min(h.root.getWidth()-width-h.dp(10),pos[0]+anchor.getWidth()/2-width/2));
                lp.y=Math.max(0,(above?h.root.getHeight()-pos[1]:pos[1]+anchor.getHeight())-h.dp(20));
                w.setAttributes(lp);
                body.setPivotY(above?10000:0);
                body.setPivotX(pos[0]+anchor.getWidth()/2-lp.x);
                body.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->v.setPivotY(above?v.getHeight():0));
            }
            dialog.show();
            w.setLayout(width,-2);
            body.setScaleX(.88f);body.setScaleY(.82f);body.setAlpha(.2f);
            body.animate().alpha(1).scaleX(1).scaleY(1).setDuration(270)
                .setInterpolator(new android.view.animation.OvershootInterpolator(.7f)).start();
        }
    }
    void welcome(){
        Sheet s=new Sheet("Welcome to Drift");
        s.note("Swipe up on the landscape for apps. Hold an app to pin it. Double tap open space to change the wallpaper, or hold it to open the studio.");
        s.item("Explore home",()->{});
        s.item("Choose photos",()->pick(false));
        s.item("Watch a folder",()->pick(true));
        s.show();
    }
    void show(){
        Sheet s=new Sheet("Home studio");
        int min=h.prefs.getInt("minutes",0);
        LinearLayout card=h.stack(true);
        card.setBackground(h.pill(0x20ffffff,22));
        ImageView photo=new ImageView(h);
        photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        if(h.sky.shown!=null)photo.setImageBitmap(h.sky.shown.image);
        photo.setBackground(h.pill(h.accent,15));photo.setClipToOutline(true);
        card.addView(photo,h.dp(54),h.dp(74));
        card.setPadding(h.dp(8),h.dp(8),h.dp(8),h.dp(8));
        String state=min==0?"Paused":"Every "+min+" min";
        TextView track=h.label("Playlist   "+(h.playlist.indexOf(h.current)+1)+" / "+h.playlist.size()+"\n"+state,14);
        track.setGravity(Gravity.CENTER_VERTICAL);track.setTextColor(h.accent);
        card.addView(track,new LinearLayout.LayoutParams(0,-1,1));
        h.press(card,()->{s.dialog.dismiss();manage();});
        for(int dir:new int[]{-1,1}){
            View control=h.apps.button(new Glyph(h,dir<0?"first":"next",h.accent),dir<0?"Undo":"Next",()->{
                s.dialog.dismiss();h.move(dir);
            });
            card.addView(control,h.dp(46),h.dp(48));
        }
        s.body.addView(card,-1,h.dp(90));
        s.row();s.tile("photos","Photos",()->pick(false));s.tile("folder","Folder",()->pick(true));
        s.tile("cycle","Rotation",this::interval);
        s.row();s.tile("clock","Clock",this::appearance);s.tile("grid","Widgets",h.widgets::edit);
        s.tile("settings","Settings",this::settings);
        s.show();
    }
    void settings(){
        Sheet s=new Sheet("Settings");
        s.item("Search preferences",this::learning);
        s.item("Sync system colors",this::sync);
        s.item("Choose default home app",()->h.open(new Intent(Settings.ACTION_HOME_SETTINGS)));
        s.show();
    }
    void learning(){
        Sheet s=new Sheet("Personal search");
        boolean enabled=h.prefs.getBoolean("learn",false);
        s.note("Drift can count app launches from this home screen in four time periods each day. More frequent apps move up among equally close search matches. Counts stay on this device. Your dock and alphabetical list stay fixed.");
        s.item(enabled?"Pause learning":"Enable local learning",()->h.prefs.edit().putBoolean("learn",!enabled).apply());
        s.item("Clear all launch counts",()->{
            SharedPreferences.Editor edit=h.prefs.edit();
            for(String key:h.prefs.getAll().keySet())if(key.startsWith("rank."))edit.remove(key);
            edit.apply();h.say("Launch counts cleared");
        });
        s.show();
    }
    void sync(){
        Sheet s=new Sheet("System colors");
        s.note("Choose Drift in Android’s live wallpaper preview to mirror your playlist. This replaces the wallpaper on the screens you select. Android controls system colors. To stop, choose another wallpaper in Settings.");
        s.item("Open wallpaper preview",()->h.open(new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,new ComponentName(h,Wall.class))));
        s.show();
    }
    void appearance(){
        Sheet s=new Sheet("Clock & atmosphere");
        boolean clock=h.prefs.getBoolean("clock",true);
        s.item(clock?"Hide clock and date":"Show clock and date",()->{
            h.prefs.edit().putBoolean("clock",!clock).apply();h.updateChip();
        });
        boolean bold=h.prefs.getBoolean("bold",false);
        s.item(bold?"Use light numerals":"Use bold numerals",()->{
            h.prefs.edit().putBoolean("bold",!bold).apply();h.updateChip();
        });
        if(h.current!=null){
            String id=h.current;
            s.item(h.depth?"Turn off landscape depth":"Try landscape depth",()->{
                h.prefs.edit().putBoolean("depth."+id,!h.depth).putBoolean("clock",true).apply();
                h.updateChip();
            });
            if(h.depth){
                s.note("Adjust the clock against the skyline. Saved for this picture.");
                SeekBar offset=new SeekBar(h);offset.setMax(100);
                offset.setProgress(h.prefs.getInt("offset."+id,50));
                offset.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                    public void onProgressChanged(SeekBar b,int v,boolean user){
                        h.prefs.edit().putInt("offset."+id,v).apply();h.placeTime();
                    }
                    public void onStartTrackingTouch(SeekBar b){s.dialog.getWindow().setDimAmount(0);}
                    public void onStopTrackingTouch(SeekBar b){s.dialog.getWindow().setDimAmount(.38f);}
                });
                s.body.addView(offset,-1,h.dp(46));
            }
        }
        s.note("Home atmosphere   ·   drag to soften the landscape");
        SeekBar softness=new SeekBar(h);softness.setMax(95);
        softness.setProgress(h.prefs.getInt("soft",0));
        softness.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int v,boolean user){
                h.prefs.edit().putInt("soft",v).apply();h.sky.invalidate();
            }
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
        });
        s.body.addView(softness,-1,h.dp(52));s.show();
    }
    void schedule(int m){
        new Library(h).schedule(m);
        h.say(m==0?"Rotation paused":"Rotation set to "+m+" min");
    }
    void interval(){
        Sheet s=new Sheet("Rotation");
        boolean shuffle=h.prefs.getBoolean("shuffle",false);
        s.item("Shuffle without repeats    "+(shuffle?"On":"Off"),()->{
            h.prefs.edit().putBoolean("shuffle",!shuffle).remove("seen").apply();interval();
        });
        s.note("Android may defer background changes to save battery. Drift catches up when you return home.");
        for(int m:new int[]{0,1,5,15,30,60,180,360,1440}){
            String title=m==0?"Pause":m<60?m+" min":m==1440?"Daily":m/60+" h";
            s.item(title+(h.prefs.getInt("minutes",0)==m?"     ✓":""),()->schedule(m));
        }
        s.show();
    }
    void manage(){
        Sheet s=new Sheet("Your playlist");
        boolean custom=!h.playlist.equals(Library.art);
        if(h.prefs.contains("folder")){
            s.note("Watching "+Uri.parse(h.prefs.getString("folder","")).getLastPathSegment()+" · Top level only");
            s.item("Refresh folder",()->h.change(Library::scan,true));
            s.item("Stop watching",()->h.change(l->{
                l.prefs.edit().remove("folder").remove("folderItems").apply();l.reload();
            },true));
        }
        if(custom)s.item("Remove current from rotation",()->h.change(l->{
            List<String> excluded=l.read("excluded");excluded.add(l.current);
            l.save("excluded",excluded);l.reload();
        },true));
        if(!new Library(h).read("excluded").isEmpty())s.item("Restore excluded photos",()->h.change(l->{
            l.prefs.edit().remove("excluded").apply();l.reload();
        },true));
        s.note(custom?"Tap a name to set it. Removing a photo here keeps the original file.":"Your photos replace these sample scenes when added.");
        ListView list=new ListView(h);
        List<String> snapshot=h.playlist;
        List<String> titles=new ArrayList<>();
        for(String key:snapshot){
            String path=Uri.parse(key).getLastPathSegment();
            if(path==null)path=key;
            titles.add((key.equals(h.current)?"✓   ":"")+path.substring(path.lastIndexOf('/')+1));
        }
        list.setAdapter(new ArrayAdapter<>(h,android.R.layout.simple_list_item_1,titles));
        list.setOnItemClickListener((p,v,i,id)->{
            s.dialog.dismiss();h.change(l->l.step(0,snapshot.get(i)),true);
        });
        list.setOnTouchListener((v,e)->{v.getParent().requestDisallowInterceptTouchEvent(true);return false;});
        s.body.addView(list,-1,h.dp(Math.min(256,52*titles.size())));s.show();
    }
    void pick(boolean folder){
        Intent i=new Intent(folder?Intent.ACTION_OPEN_DOCUMENT_TREE:Intent.ACTION_OPEN_DOCUMENT);
        if(!folder)i.addCategory(Intent.CATEGORY_OPENABLE).setType("image/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try{h.startActivityForResult(i,folder?2:1);}catch(Exception e){h.say("No file picker found");}
    }
    void receive(int code,Intent data){
        if(code!=1&&code!=2)return;
        List<Uri> picks=new ArrayList<>();
        if(data.getClipData()!=null)for(int i=0;i<data.getClipData().getItemCount();i++)
            picks.add(data.getClipData().getItemAt(i).getUri());
        else if(data.getData()!=null)picks.add(data.getData());
        h.change(l->{
            LinkedHashSet<String> manual=new LinkedHashSet<>(l.read("picked"));
            List<String> excluded=l.read("excluded");
            String first=null;
            for(Uri u:picks){
                try{h.getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);}
                catch(Exception e){l.error="Access could not be saved. Choose a local folder or photo.";continue;}
                if(code==2){
                    l.prefs.edit().putString("folder",u.toString()).remove("folderItems").apply();
                    l.scan();break;
                }
                manual.add(u.toString());excluded.remove(u.toString());
                if(first==null)first=u.toString();
            }
            l.save("picked",manual);l.save("excluded",excluded);l.reload();l.step(0,first);
        },true);
    }
}
