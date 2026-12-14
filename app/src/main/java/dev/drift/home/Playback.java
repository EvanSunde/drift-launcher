package dev.drift.home;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.media.MediaMetadata;
import android.media.session.*;
import android.media.session.MediaController;
import android.os.*;
import android.provider.Settings;
import android.service.notification.*;
import android.view.*;
import android.widget.*;
import java.lang.ref.WeakReference;
import java.util.*;

/** System binding requires the user's notification access grant. No notification history. */
public final class Playback extends NotificationListenerService {
    static volatile Playback connected;
    public void onNotificationPosted(StatusBarNotification n){alertChanged();}
    public void onNotificationRemoved(StatusBarNotification n){alertChanged();}
    static void alertChanged(){
        Home h=visible.get();if(h!=null)h.main.post(()->{if(h.active)h.deck.signals.notifications();});
    }
    static WeakReference<Home> visible=new WeakReference<>(null);
    public void onListenerConnected(){connected=this;refresh();}
    public void onListenerDisconnected(){if(connected==this)connected=null;refresh();}
    public void onDestroy(){if(connected==this)connected=null;refresh();super.onDestroy();}
    static void refresh(){
        Home home=visible.get();
        if(home!=null)home.main.post(()->{if(home.active){home.player.connect();home.deck.signals.notifications();}});
    }
    static boolean allowed(Home home){
        try{return home.getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(new ComponentName(home,Playback.class));}
        catch(RuntimeException unavailable){return false;}
    }
    static void settings(Home h){
        Studio.Sheet s=h.studio.new Sheet("Media & alerts");
        s.note("Android notification access lets Drift read notifications and control active media. Drift shows playback on Home and previews on the app you hold. It saves no notification history.");
        boolean access=allowed(h);
        s.line("settings",access?"Manage Android access":"Grant notification access",()->h.open(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        for(String key:new String[]{"showPlayer","showAlerts"}){
            boolean enabled=h.prefs.getBoolean(key,true);
            s.toggle(key.equals("showPlayer")?"play":"stack",key.equals("showPlayer")?"Home player":"App previews",enabled,()->{
                h.prefs.edit().putBoolean(key,!enabled).apply();h.player.connect();settings(h);
            });
        }
        s.show();
    }
    static void previews(Home h,Studio.Sheet sheet,String pkg){
        if(connected==null||!h.prefs.getBoolean("showAlerts",true)||h.getSystemService(KeyguardManager.class).isDeviceLocked())return;
        try{
            StatusBarNotification[] alerts=connected.getActiveNotifications();
            if(alerts==null)return;
            int count=0;
            for(StatusBarNotification sbn:alerts){
                if(!pkg.equals(sbn.getPackageName())||!sbn.getUser().equals(android.os.Process.myUserHandle()))continue;
                Notification n=sbn.getNotification();
                if(n.visibility==Notification.VISIBILITY_SECRET||(n.flags&Notification.FLAG_GROUP_SUMMARY)!=0
                    ||n.extras.containsKey(Notification.EXTRA_MEDIA_SESSION))continue;
                CharSequence title=n.extras.getCharSequence(Notification.EXTRA_TITLE);
                CharSequence message=n.extras.getCharSequence(Notification.EXTRA_TEXT);
                if(title==null&&message==null)continue;
                TextView t=h.label((title==null?"":title+"\n")+(message==null?"":message.toString()),13);
                t.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);t.setMaxLines(2);
                t.setEllipsize(android.text.TextUtils.TruncateAt.END);t.setBackground(h.pill(0x13ffffff,14));
                t.setPadding(h.dp(12),0,h.dp(12),0);
                if(n.contentIntent!=null)h.press(t,()->{
                    sheet.dialog.dismiss();
                    try{n.contentIntent.send();}catch(PendingIntent.CanceledException e){h.say("Notification expired");}
                });
                LinearLayout preview=h.stack(true);
                preview.addView(t,new LinearLayout.LayoutParams(0,-1,1));
                if(h.assist.enabled()&&message!=null&&Notification.CATEGORY_MESSAGE.equals(n.category)){
                    preview.addView(h.apps.button(new Glyph(h,"reply",sheet.tone),"Suggest replies",()->{
                        sheet.dialog.dismiss();h.assist.analyze(message.toString(),true);
                    }),h.dp(44),h.dp(48));
                }
                sheet.body.addView(preview,-1,h.dp(54));
                if(++count==2)break;
            }
        }catch(RuntimeException ignored){}
    }

    static final class Player extends MediaController.Callback {
        final Home h;
        final LinearLayout slot;
        final MediaSessionManager manager;
        MediaController media;
        boolean listening;
        final MediaSessionManager.OnActiveSessionsChangedListener sessions=this::choose;
        Player(Home h){
            this.h=h;manager=h.getSystemService(MediaSessionManager.class);
            slot=h.stack(true);slot.setVisibility(View.GONE);
            h.base.addView(slot,-1,-2);
        }
        void connect(){
            disconnect();
            if(!h.active||!h.prefs.getBoolean("showPlayer",true)||!allowed(h)){render();return;}
            try{
                ComponentName component=new ComponentName(h,Playback.class);
                manager.addOnActiveSessionsChangedListener(sessions,component,h.main);listening=true;
                choose(manager.getActiveSessions(component));
            }catch(RuntimeException unavailable){disconnect();render();}
        }
        void disconnect(){
            if(listening){manager.removeOnActiveSessionsChangedListener(sessions);listening=false;}
            if(media!=null)media.unregisterCallback(this);
            media=null;renderMenu();
        }
        void choose(List<MediaController> list){
            if(media!=null)media.unregisterCallback(this);
            media=null;
            if(list!=null)for(MediaController candidate:list){
                PlaybackState state=candidate.getPlaybackState();
                if(state==null)continue;
                if(state.getState()==PlaybackState.STATE_PLAYING){media=candidate;break;}
                if(media==null&&state.getState()==PlaybackState.STATE_PAUSED)media=candidate;
            }
            if(media!=null)media.registerCallback(this,h.main);
            render();
        }
        int lastState=-1;
        long lastActions=-1;
        LinearLayout menuSlot;
        String menuPackage;
        void attach(Studio.Sheet sheet,String pkg){
            menuSlot=h.stack(true);menuPackage=pkg;
            LinearLayout target=menuSlot;
            sheet.body.addView(menuSlot,-1,h.dp(60));
            sheet.dialog.setOnDismissListener(d->{if(menuSlot==target){menuSlot=null;menuPackage=null;}});
            renderMenu();
        }
        void renderMenu(){
            if(menuSlot==null)return;
            menuSlot.removeAllViews();
            View transport=media!=null&&media.getPackageName().equals(menuPackage)
                &&!h.getSystemService(KeyguardManager.class).isDeviceLocked()?controls(media):null;
            menuSlot.setVisibility(transport==null?View.GONE:View.VISIBLE);
            if(transport!=null)menuSlot.addView(transport,-1,-1);
        }
        public void onMetadataChanged(MediaMetadata data){render();}
        public void onPlaybackStateChanged(PlaybackState state){
            if(state==null||state.getState()!=lastState||state.getActions()!=lastActions)render();
        }
        public void onSessionDestroyed(){connect();}
        void render(){
            renderMenu();

            boolean show=media!=null&&listening&&h.getResources().getConfiguration().screenHeightDp>=460
                &&!h.getSystemService(KeyguardManager.class).isDeviceLocked();
            PlaybackState state=show?media.getPlaybackState():null;
            lastState=state==null?-1:state.getState();lastActions=state==null?-1:state.getActions();
            View controls=show?controls(media):null;
            slot.removeAllViews();slot.setVisibility(controls==null?View.GONE:View.VISIBLE);
            if(controls!=null){
                slot.addView(controls,-1,h.dp(62));slot.setPadding(0,h.dp(5),0,h.dp(5));
            }
            h.deck.refresh();
        }
        View controls(MediaController m){
            PlaybackState state=m.getPlaybackState();
            if(state==null)return null;
            MediaMetadata data=m.getMetadata();
            boolean playing=state.getState()==PlaybackState.STATE_PLAYING;
            LinearLayout card=h.stack(true);
            card.setPadding(h.dp(8),0,h.dp(4),0);
            Bitmap art=data==null?null:data.getDescription().getIconBitmap();
            int color=h.accent;
            if(art!=null&&!art.isRecycled()){
                ImageView cover=new ImageView(h);cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
                cover.setBackground(h.pill(h.ink,12));cover.setClipToOutline(true);cover.setImageBitmap(art);
                card.addView(cover,h.dp(42),h.dp(42));
                if(art.getConfig()!=Bitmap.Config.HARDWARE)color=Glass.sample(Bitmap.createScaledBitmap(art,16,16,true),color);
            }
            if(menuSlot!=null)card.setBackground(new Glass(h,color,22,false));
            LinearLayout labels=h.stack(false);
            CharSequence track=data==null?null:data.getDescription().getTitle();
            CharSequence artist=data==null?null:data.getDescription().getSubtitle();
            TextView title=h.label(track==null?"Now playing":track.toString(),14);
            TextView by=h.label(artist==null?"":artist.toString(),12);
            for(TextView v:new TextView[]{title,by}){
                v.setShadowLayer(h.dp(5),0,1,0xdd000000);v.setGravity(Gravity.CENTER_VERTICAL);v.setMaxLines(1);v.setEllipsize(android.text.TextUtils.TruncateAt.END);
            }
            by.setTextColor(color);labels.addView(title,-1,-2);if(artist!=null)labels.addView(by,-1,-2);
            card.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
            if(menuSlot==null)h.hold(labels,()->expand(m));
            h.press(labels,()->{
                Intent launch=h.getPackageManager().getLaunchIntentForPackage(m.getPackageName());
                if(launch!=null)h.open(launch);
            });
            MediaController.TransportControls transport=m.getTransportControls();
            long keys=state.getActions();
            if((keys&PlaybackState.ACTION_SKIP_TO_PREVIOUS)!=0)add(card,"prev","Previous",transport::skipToPrevious);
            if((keys&(PlaybackState.ACTION_PLAY_PAUSE|(playing?PlaybackState.ACTION_PAUSE:PlaybackState.ACTION_PLAY)))!=0)
                add(card,playing?"pause":"play",playing?"Pause":"Play",playing?transport::pause:transport::play);
            if((keys&PlaybackState.ACTION_SKIP_TO_NEXT)!=0)add(card,"skip","Next",transport::skipToNext);
            return card;
        }
        void expand(MediaController m){
            Studio.Sheet s=h.studio.new Sheet("Now playing");
            attach(s,m.getPackageName());
            MediaMetadata data=m.getMetadata();PlaybackState state=m.getPlaybackState();
            long duration=data==null?0:data.getLong(MediaMetadata.METADATA_KEY_DURATION);
            if(duration>0&&state!=null&&(state.getActions()&PlaybackState.ACTION_SEEK_TO)!=0){
                SeekBar bar=new SeekBar(h);bar.setMax(1000);
                TextView position=h.label("",13);position.setTextColor(h.accent);
                final boolean[] held={false};
                bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                    public void onStartTrackingTouch(SeekBar v){held[0]=true;}
                    public void onStopTrackingTouch(SeekBar v){
                        try{m.getTransportControls().seekTo(duration*v.getProgress()/1000);}catch(RuntimeException ignored){}
                        held[0]=false;
                    }
                    public void onProgressChanged(SeekBar v,int n,boolean user){
                        position.setText(android.text.format.DateUtils.formatElapsedTime(duration*n/1000000)+"   /   "+
                            android.text.format.DateUtils.formatElapsedTime(duration/1000));
                    }
                });
                s.body.addView(bar,-1,h.dp(48));s.body.addView(position,-1,h.dp(32));
                Runnable tick=new Runnable(){
                    public void run(){
                        if(!s.dialog.isShowing())return;
                        PlaybackState live=m.getPlaybackState();
                        if(live==null)return;
                        if(!held[0]){
                            long pos=live.getPosition();
                            if(live.getState()==PlaybackState.STATE_PLAYING&&live.getLastPositionUpdateTime()>0)
                                pos+=(long)((SystemClock.elapsedRealtime()-live.getLastPositionUpdateTime())*live.getPlaybackSpeed());
                            bar.setProgress((int)Math.max(0,Math.min(1000,pos*1000/duration)));
                        }
                        bar.postDelayed(this,1000);
                    }
                };
                bar.post(tick);
            }
            s.item("Close",()->{});s.show();
        }
        void add(LinearLayout parent,String glyph,String description,Runnable action){
            parent.addView(h.apps.button(new Glyph(h,glyph,Color.WHITE),description,()->{
                try{action.run();}catch(RuntimeException e){connect();}
            }),h.dp(44),h.dp(48));
        }
    }
}
