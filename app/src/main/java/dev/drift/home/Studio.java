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
        boolean compact;
        int tone=h.accent;
        LinearLayout body=h.stack(false);
        Sheet(String heading){
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            ScrollView scroll=new ScrollView(h);
            scroll.addView(body);
            body.setPadding(h.dp(14),h.dp(6),h.dp(14),h.dp(18));
            body.setBackground(new Glass(h,h.accent,26,false));
            TextView title=h.label(heading,20);
            title.setTextColor(h.accent);title.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            title.setPadding(h.dp(12),h.dp(12),0,h.dp(12));
            body.addView(title,-1,-2);
            title.setOnTouchListener(new SheetPull(h,dialog,body));
            dialog.setContentView(scroll);
            Window w=dialog.getWindow();w.setGravity(Gravity.BOTTOM);
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setDimAmount(.27f);
            dialog.setCanceledOnTouchOutside(true);
        }
        void compact(int color){
            compact=true;tone=color;
            body.setPadding(h.dp(12),h.dp(9),h.dp(12),h.dp(10));
            body.setBackground(new Glass(h,color,24,false));
            dialog.getWindow().setDimAmount(.19f);
            TextView title=(TextView)body.getChildAt(0);
            title.setTextSize(17);title.setTextColor(Color.WHITE);title.setMaxLines(1);
            title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        }
        void note(String text){
            TextView t=h.label(text,14);t.setTextColor(0xcfffffff);t.setGravity(Gravity.START);
            t.setPadding(h.dp(12),h.dp(6),h.dp(10),h.dp(14));body.addView(t,-1,-2);
        }
        void item(String text,Runnable run){line("right",text,run);}
        void line(String icon,String text,Runnable run){
            LinearLayout row=h.stack(true);
            row.setPadding(h.dp(10),0,h.dp(8),0);
            row.addView(new Glyph(h,icon,tone),h.dp(19),h.dp(19));
            TextView t=h.label(text,14);t.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            t.setMaxLines(2);t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            row.addView(t,new LinearLayout.LayoutParams(0,-1,1));
            if(!icon.equals("right"))row.addView(new Glyph(h,"right",0x99ffffff),h.dp(16),h.dp(16));
            h.press(row,()->{dialog.dismiss();run.run();});
            body.addView(row,-1,h.dp(48));
        }
        void toggle(String icon,String text,boolean enabled,Runnable change){
            LinearLayout row=h.stack(true);
            row.setPadding(h.dp(10),0,h.dp(6),0);
            row.addView(new Glyph(h,icon,tone),h.dp(19),h.dp(19));
            TextView title=h.label(text,14);title.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            row.addView(title,new LinearLayout.LayoutParams(0,-1,1));
            Switch sw=new Switch(h);sw.setChecked(enabled);
            sw.setClickable(false);sw.setFocusable(false);
            sw.setThumbTintList(android.content.res.ColorStateList.valueOf(enabled?tone:0xffbebec5));
            row.addView(sw,-2,-1);
            row.setContentDescription(text+(enabled?", on":", off"));
            h.press(row,()->{dialog.dismiss();change.run();});
            body.addView(row,-1,h.dp(48));
        }
        LinearLayout actions;
        void row(){
            actions=h.stack(true);
            body.addView(actions,-1,-2);
        }
        void tile(String kind,String caption,Runnable run){
            tile(new Glyph(h,kind,tone),caption,run);
        }
        void tile(View icon,String caption,Runnable run){
            LinearLayout tile=h.stack(false);
            tile.setBackground(compact?null:h.pill(0x0dffffff,20));
            int side=h.dp(icon instanceof Glyph?(compact?20:23):36);
            tile.addView(icon,side,side);
            TextView name=h.label(caption,13);name.setMaxLines(1);name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            name.setPadding(2,h.dp(5),2,0);name.setAutoSizeTextTypeUniformWithConfiguration(10,13,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            tile.addView(name,-1,-2);
            h.press(tile,()->{dialog.dismiss();run.run();});
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,h.dp(compact?58:67),1);
            lp.setMargins(h.dp(3),h.dp(3),h.dp(3),h.dp(3));
            actions.addView(tile,lp);
        }
        void show(){present(null);}
        void present(View anchor){
            Window w=dialog.getWindow();
            w.setWindowAnimations(0);
            int width=Math.min(h.root.getWidth()-h.dp(20),h.dp(anchor==null?442:304));
            if(width<=0)width=h.dp(330);
            if(anchor!=null){
                int[] pos=new int[2];anchor.getLocationInWindow(pos);
                int mid=pos[1]+anchor.getHeight()/2;
                boolean above=mid>h.root.getHeight()/2;
                w.setGravity((above?Gravity.BOTTOM:Gravity.TOP)|Gravity.LEFT);
                WindowManager.LayoutParams lp=w.getAttributes();
                lp.x=Math.max(h.dp(10),Math.min(h.root.getWidth()-width-h.dp(10),pos[0]+anchor.getWidth()/2-width/2));
                lp.y=Math.max(0,(above?h.root.getHeight()-pos[1]:pos[1]+anchor.getHeight())-h.dp(20));
                int space=(above?pos[1]:h.root.getHeight()-pos[1]-anchor.getHeight())-h.dp(26);
                if(space<h.dp(280)){lp.y=h.dp(12);lp.gravity=Gravity.BOTTOM|Gravity.LEFT;}
                w.setAttributes(lp);
                body.setPivotY(0);
                body.setPivotX(pos[0]+anchor.getWidth()/2-lp.x);
                body.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->v.setPivotY(above?v.getHeight():0));
            }
            dialog.show();
            w.setLayout(width,-2);
            if(h.prefs.getBoolean("calm",false))return;
            body.setScaleX(.88f);body.setScaleY(.82f);body.setAlpha(.2f);
            body.animate().alpha(1).scaleX(1).scaleY(1).setDuration(270)
                .setInterpolator(new android.view.animation.OvershootInterpolator(.7f)).start();
        }
    }
    void welcome(){
        Sheet s=new Sheet("Welcome to Drift");
        s.note("Swipe up for apps or right for widgets. Hold an icon to add it to the dock. Double tap open space for a new wallpaper, or hold it to open Home studio.");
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
        for(int dir:new int[]{-1,2,1}){
            View control=h.apps.button(new Glyph(h,dir<0?"first":dir==2?"shuffle":"next",h.accent),dir<0?"Undo":dir==2?"Random photo":"Next",()->{
                s.dialog.dismiss();h.move(dir);
            });
            card.addView(control,h.dp(42),h.dp(48));
        }
        s.body.addView(card,-1,h.dp(90));
        s.row();s.tile("photos","Wallpaper",this::wallpapers);s.tile("clock","Clock",this::appearance);
        s.tile("colors","Style",this::style);
        s.row();s.tile("grid","Layout",this::layout);s.tile("stack","Stack",h.deck::settings);
        s.tile("settings","Settings",this::settings);
        s.row();s.tile("home","Modes",h.modes::show);s.tile("note","Notes",this::scratchpad);
        s.tile("spark","On device",h.assist::show);
        s.show();
    }
    void wallpapers(){
        Sheet s=new Sheet("Wallpaper");
        s.row();s.tile("photos","Add photos",()->pick(false));s.tile("folder","Watch folder",()->pick(true));s.tile("cycle","Rotation",this::interval);
        s.line("stack","Manage playlists",this::manage);s.line("colors","System colors",this::sync);
        s.show();
    }
    void layout(){
        Sheet s=new Sheet("Layout");
        s.row();s.tile("grid","Widgets",h.widgets::edit);s.tile("folder","Folders",h.folders::manage);
        s.tile("pin","Dock",()->h.apps.chooseDock());
        s.line("grid","Drawer columns     "+h.apps.gridColumns(),()->{h.apps.layoutButton.performClick();layout();});
        s.line("gesture","Gestures and motion",this::gestures);
        s.show();
    }
    void gestures(){
        Sheet s=new Sheet("Gestures");
        boolean calm=h.prefs.getBoolean("calm",false);
        s.toggle("cycle","Reduced motion",calm,()->{h.prefs.edit().putBoolean("calm",!calm).apply();gestures();});
        boolean glide=h.prefs.getBoolean("glide",true);
        s.toggle("gesture","Glide to open",glide,()->{h.prefs.edit().putBoolean("glide",!glide).apply();gestures();});
        boolean left=h.prefs.getBoolean("leftRail",false);
        s.toggle("stack","Left-hand alphabet",left,()->{
            h.prefs.edit().putBoolean("leftRail",!left).apply();h.apps.rail();gestures();
        });
        s.note("Double tap open space");
        int tap=h.prefs.getInt("tap",0);
        s.row();int i=0;
        for(String name:new String[]{"Wallpaper","Search","Notes"}){
            int action=i++;
            s.tile(new String[]{"photos","search","note"}[action],(tap==action?"✓ ":"")+name,()->h.prefs.edit().putInt("tap",action).apply());
        }
        s.note("Swipe sideways over apps to glide. Slide from a held icon to a shortcut. Release to choose or move away to cancel.");
        s.show();
    }
    void scratchpad(){
        h.deck.signals.record("notes");
        Sheet s=new Sheet("Scratchpad");
        EditText input=new EditText(s.dialog.getContext());
        input.setHint("A thought, list or link…");
        input.setText(h.prefs.getString("note",""));
        input.setGravity(Gravity.TOP);input.setPadding(h.dp(16),h.dp(14),h.dp(16),h.dp(14));
        input.setBackground(h.pill(0x13ffffff,18));
        input.setTextColor(Color.WHITE);input.setHintTextColor(0x98ffffff);
        s.body.addView(input,-1,h.dp(156));
        s.row();
        s.tile("note","Copy",()->{
            h.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Note",input.getText().toString()));
        });
        if(h.assist.enabled()){
            s.tile("spark","Actions",()->h.assist.analyze(input.getText().toString(),false));
            s.tile("reply","Replies",()->h.assist.analyze(input.getText().toString(),true));
        }
        s.tile("check","Done",()->{});
        s.dialog.setOnDismissListener(d->{h.prefs.edit().putString("note",input.getText().toString()).apply();h.deck.refresh();if(h.shelf.built)h.shelf.build();});
        s.dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        s.show();input.requestFocus();input.setSelection(input.length());
    }
    void style(){
        Sheet s=new Sheet("Appearance");
        s.note("Choose a highlight for controls, or match the wallpaper.");
        s.row();
        int[] tones={0,0xffb9d6ff,0xffb4ebca,0xffffc192,0xffdbbfff,0xfff5f3ef};
        String[] labels={"Auto","Sky","Mint","Apricot","Iris","Pearl"};
        for(int i=0;i<tones.length;i++){
            int color=tones[i];
            if(i==3)s.row();
            View dot=new View(h);
            dot.setBackground(h.pill(i==0&&h.sky.shown!=null?h.sky.shown.accent:color,22));
            s.tile(dot,labels[i],()->{
                h.prefs.edit().putInt("fixedAccent",color).apply();
                if(h.sky.shown!=null)h.tint(h.sky.shown.accent,h.sky.shown.ink);
                h.apps.filter();h.apps.updateIndicator(false);h.apps.recolor();
            });
        }
        if(android.os.Build.VERSION.SDK_INT>=33){
            boolean themed=h.prefs.getBoolean("themed",true);
            s.toggle("colors","Themed app icons",themed,()->{
                h.prefs.edit().putBoolean("themed",!themed).apply();h.apps.recolor();
            });
        }
        boolean appGlow=h.prefs.getBoolean("appGlow",false);
        s.row();
        for(int i=0;i<2;i++){
            boolean fromApp=i==1;
            s.tile(fromApp?"grid":"photos",fromApp?"App glow":"Wallpaper glow",()->{
                h.prefs.edit().putBoolean("appGlow",fromApp).apply();h.apps.recolor();
            });
            if(appGlow==fromApp)s.actions.getChildAt(i).setBackground(h.pill(Glass.alpha(h.accent,57),18));
        }
        boolean lens=h.prefs.getBoolean("lens",true);
        s.toggle("grid","Glass on original icons",lens,()->{
            h.prefs.edit().putBoolean("lens",!lens).apply();h.apps.recolor();
        });
        boolean calm=h.prefs.getBoolean("calm",false);
        s.toggle("cycle","Reduced motion",calm,()->h.prefs.edit().putBoolean("calm",!calm).apply());
        s.show();
    }
    void settings(){
        Sheet s=new Sheet("Settings");
        s.row();s.tile("play","Media",()->Playback.settings(h));s.tile("gesture","Gestures",this::gestures);
        s.tile("spark","Learning",this::learning);
        s.line("stack","Smart stack",h.deck::settings);
        s.line("colors","Sync system colors",this::sync);
        s.line("home","Default home",()->h.open(new Intent(Settings.ACTION_HOME_SETTINGS)));
        s.show();
    }
    void learning(){
        Sheet s=new Sheet("Personal search");
        boolean enabled=h.prefs.getBoolean("learn",false);
        s.note("Learn from app launches, time, weekday, headphones, workspace, sequences and when you open Notes. Counts stay on this device.");
        s.toggle("spark","Local learning",enabled,()->{
            h.prefs.edit().putBoolean("learn",!enabled).apply();h.deck.previous=null;
            h.deck.signals.start();h.deck.refresh();learning();
        });
        if(enabled){
            s.note("Optional signals use a short sensor sample on Home or recent notifying apps. No raw samples or notification history are saved.");
            for(String key:new String[]{"surroundings","alertRank"}){
                boolean on=h.prefs.getBoolean(key,false),sensors=key.equals("surroundings");
                s.toggle(sensors?"gesture":"stack",sensors?"Light and movement":"Recent notifications",on,()->{
                    h.prefs.edit().putBoolean(key,!on).apply();h.deck.signals.start();h.deck.refresh();
                    if(!sensors&&!on&&!Playback.allowed(h))Playback.settings(h);else learning();
                });
            }
        }
        s.item("Clear all launch counts",()->{
            SharedPreferences.Editor edit=h.prefs.edit();
            for(String key:h.prefs.getAll().keySet())if(key.startsWith("context.")||key.startsWith("rank.")||key.startsWith("pair.")||key.startsWith("lastUsed.")||key.startsWith("routine."))edit.remove(key);
            edit.apply();h.deck.previous=null;h.deck.refresh();h.say("Launch counts cleared");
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
        s.line("settings","Design and position",h.design::editor);
        boolean clock=h.prefs.getBoolean("clock",true);
        s.toggle("clock","Clock and date",clock,()->{
            h.prefs.edit().putBoolean("clock",!clock).apply();h.updateChip();
        });
        boolean ml=h.prefs.getBoolean("ml",true);
        s.toggle("stack","Automatic depth",ml,()->{
            if(ml)h.engine.disable();
            h.prefs.edit().putBoolean("ml",!ml).apply();h.updateChip();
            if(!ml)h.engine.detect(h.sky.shown,false);
        });
        if(h.current!=null){
            String id=h.current;
            if(!Library.art.contains(id))s.note(h.engine.state);
            s.row();
            s.tile("photos","ML Kit",()->h.engine.detect(h.sky.shown,true));
            s.tile("grid","Refine",()->{if(h.sky.shown!=null)new Subject(h,h.sky.shown).edit();});
            s.tile("clock",h.depth?"Depth off":"Skyline",()->{
                h.prefs.edit().putBoolean("depth."+id,!h.depth).putBoolean("clock",true).apply();
                h.updateChip();
            });
            if(h.depth){
                s.note("Adjust the clock position for this picture.");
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
        boolean shuffle=h.prefs.getBoolean("shuffle",true);
        s.toggle("shuffle","Shuffle",shuffle,()->{
            h.prefs.edit().putBoolean("shuffle",!shuffle).remove("seen").apply();interval();
        });
        s.note("Android may defer background changes to save battery. Drift catches up when you return home.");
        int pos=0;for(int m:new int[]{0,1,5,15,30,60,180,360,1440}){
            if(pos++%3==0)s.row();
            String title=m==0?"Pause":m<60?m+" min":m==1440?"Daily":m/60+" h";
            s.tile(h.prefs.getInt("minutes",0)==m?"check":m==0?"pause":"clock",title,()->schedule(m));
        }
        s.show();
    }
    void manage(){
        Sheet s=new Sheet(h.prefs.getString("playlistName","Your playlist"));
        CollectionsSheet library=new CollectionsSheet(h);
        library.grid(s);
        s.row();
        s.tile("photos","Add",()->pick(false));
        s.tile("pin","Save",library::save);
        s.tile("folder","Playlists",library::open);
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
        if(!custom)s.note("Choose photos or a folder to replace the sample scenes.");
        s.show();
    }
    void pick(boolean folder){
        Intent i=new Intent(folder?Intent.ACTION_OPEN_DOCUMENT_TREE:Intent.ACTION_OPEN_DOCUMENT);
        if(!folder)i.addCategory(Intent.CATEGORY_OPENABLE).setType("image/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try{h.startActivityForResult(i,folder?2:1);}catch(Exception e){h.say("No file picker found");}
    }
    void receive(int code,Intent data){
        if(code==Assist.PICK&&data.getData()!=null){h.assist.scan(data.getData());return;}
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
