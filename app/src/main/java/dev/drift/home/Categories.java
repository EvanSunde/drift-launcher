package dev.drift.home;

import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.regex.Pattern;

/** Local classification, with an explicit choice taking precedence over app metadata. */
final class Categories extends BaseAdapter {
    static final String[] names={"Social","Messages","Media","Music","Photos","Games",
        "Productivity","Reading","Education","Finance","Shopping","Travel","Health","Browsers","Tools","Other"};
    private static final int[] colors={0xffd8a3eb,0xff9acfff,0xffffa28f,0xff94dcb3,0xfffac18e,0xffb5a2ff,
        0xffa2b5ff,0xffffcc96,0xffa1dbcf,0xff7bd8bf,0xffffaac2,0xff99d0ed,0xfffab9ad,0xffadb9ee,0xffbccade,0xffd5c9be};
    private static final String[] terms={
        "instagram|facebook|snapchat|twitter|threads|reddit|linkedin|pinterest|mastodon|tiktok|bluesky|com.twitter.android",
        "whatsapp|telegram|messenger|signal|discord|wechat|viber|dialer|phone|contacts|messages|messaging|gmail|outlook|mail|email|teams|meet|zoom|skype|mms|calls|sms|truecaller",
        "youtube|netflix|primevideo|hotstar|video|movies|tv|vlc|twitch|disneyplus|crunchyroll|plex|reels",
        "music|spotify|soundcloud|podcast|audio|shazam|equalizer|tidal|deezer|radio|bandcamp|gaana|jiosaavn",
        "camera|photos|photo|gallery|lightroom|snapseed|picsart|capcut|canva|pixellab|photography|gcam",
        "game|games|roblox|minecraft|pubg|freefire|chess|supercell|mihoyo|fortnite|unity3d|candycrush",
        "docs|notion|sheets|tasks|calendar|notes|keep|office|word|excel|powerpoint|todoist|drive|dropbox|onedrive|slack|github|trello|pdf|scanner|memo|writer|obsidian",
        "news|kindle|books|reader|medium|feedly|wikipedia|read|comics|manga",
        "learning|duolingo|classroom|udemy|academy|education|coursera|study|school|dictionary|translate",
        "bank|banking|wallet|pay|paypal|phonepe|paytm|bhim|tez|gpay|googlepay|upi|money|finance|revolut|hdfc|sbi|cred|zerodha|binance",
        "amazon|shopping|shop|flipkart|ebay|myntra|zomato|swiggy|blinkit|meesho|food|doordash|zepto|store|vending|delivery",
        "maps|navigation|uber|ola|rapido|transit|train|travel|waze|airbnb|booking|irctc|flights|metro|taxi",
        "fitness|fit|health|workout|steps|strava|sleep|running|meditation|yoga",
        "chrome|browser|firefox|opera|brave|duckduckgo|edge|vivaldi|internet|bing|googlequicksearchbox",
        "settings|clock|calculator|compass|recorder|weather|files|filemanager|documentsui|manager|security|authenticator|vpn|backup|assistant|launcher|tool|tools|password|clockpackage|downloads|remote|terminal|termux|system|cleaner|wallpaper|drift|flashlight"
    };
    static final Pattern[] rules=new Pattern[terms.length];
    static {
        for(int i=0;i<rules.length;i++)rules[i]=Pattern.compile("(^|[^a-z0-9])(?:"+terms[i]+")([^a-z0-9]|$)");
    }
    static int infer(String label,String pkg,int declared){
        if(declared==0)return 5;
        String title=label.toLowerCase(Locale.ROOT), key=pkg.toLowerCase(Locale.ROOT);
        if(title.contains("youtube music")||key.contains("youtube.music"))return 3;
        if(key.contains("google.android.apps.nbu.paisa")||key.contains("walletnfcrel"))return 9;
        if(key.contains("amazon.avod"))return 2;
        for(String s:new String[]{title,key})for(int i=0;i<rules.length;i++)
            if(rules[i].matcher(s).find())return i;
        int[] androidMap={5,3,2,4,0,7,11,6,14};
        return declared<0||declared>=androidMap.length?15:androidMap[declared];
    }

    final Apps apps;
    final Home h;
    final GridView view;
    final ArrayList<Integer> groups=new ArrayList<>();
    final List<List<Apps.Entry>> members=new ArrayList<>();
    Categories(Apps a){
        apps=a;h=a.h;view=new GridView(h);
        for(String name:names)members.add(new ArrayList<>());
        view.setNumColumns(h.getResources().getConfiguration().screenWidthDp>=560?3:2);
        view.setHorizontalSpacing(h.dp(12));view.setVerticalSpacing(h.dp(12));
        view.setPadding(0,h.dp(16),0,h.dp(14));
        view.setVerticalScrollBarEnabled(false);
        view.setSelector(h.pill(0x25ffffff,24));
        view.setAdapter(this);
        view.setOnItemClickListener((p,v,i,id)->apps.switchTab(1,groups.get(i)));
    }
    int assigned(Apps.Entry a){
        int id=h.prefs.getInt("category."+a.key,a.category);
        return id<0||id>=names.length?15:id;
    }
    void rebuild(){
        groups.clear();
        for(List<Apps.Entry> group:members)group.clear();
        for(Apps.Entry entry:apps.all)members.get(assigned(entry)).add(entry);
        for(int i=0;i<names.length;i++)if(!members.get(i).isEmpty())groups.add(i);
        groups.sort((x,y)->x==15?1:y==15?-1:Integer.compare(members.get(y).size(),members.get(x).size()));
        notifyDataSetChanged();
    }
    void move(Apps.Entry entry){
        Studio.Sheet sheet=h.studio.new Sheet("Move to category");
        ArrayList<String> titles=new ArrayList<>(Arrays.asList(names));
        titles.add(0,"Automatic · "+names[entry.category]);
        ListView list=new ListView(h);
        list.setChoiceMode(ListView.CHOICE_MODE_SINGLE);
        list.setAdapter(new ArrayAdapter<>(sheet.dialog.getContext(),android.R.layout.simple_list_item_single_choice,titles));
        list.setItemChecked(h.prefs.getInt("category."+entry.key,-1)+1,true);
        list.setOnItemClickListener((p,v,i,id)->{
            String key="category."+entry.key;
            if(i==0)h.prefs.edit().remove(key).apply();
            else h.prefs.edit().putInt(key,i-1).apply();
            sheet.dialog.dismiss();rebuild();
            if(apps.group>=0 && members.get(apps.group).isEmpty())apps.group=-1;
            apps.filter();h.say(entry.title+" · "+names[assigned(entry)]);
        });
        list.setOnTouchListener((v,e)->{v.getParent().requestDisallowInterceptTouchEvent(true);return false;});
        sheet.body.addView(list,-1,Math.min(h.dp(440),h.root.getHeight()/2));sheet.show();
    }
    public int getCount(){return groups.size();}
    public Object getItem(int i){return groups.get(i);}
    public long getItemId(int i){return groups.get(i);}
    final class Card extends LinearLayout {
        final TextView name,total;
        final ImageView[] icons=new ImageView[3];
        Card(){
            super(h);setStateListAnimator(apps.pressAnimator());setOrientation(VERTICAL);setGravity(Gravity.CENTER_VERTICAL);
            int pad=h.dp(h.getResources().getConfiguration().screenWidthDp<360?11:15);
            setPadding(pad,0,pad,0);
            setLayoutParams(new AbsListView.LayoutParams(-1,h.dp(132)));
            LinearLayout strip=h.stack(true);strip.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            int size=h.dp(h.getResources().getConfiguration().screenWidthDp<360?30:34);
            for(int i=0;i<3;i++){
                ImageView icon=icons[i]=new ImageView(h);
                LayoutParams lp=new LayoutParams(size,size);
                lp.rightMargin=h.dp(4);strip.addView(icon,lp);
            }
            addView(strip,-1,h.dp(41));addView(new Space(h),1,h.dp(10));
            name=h.label("",17);total=h.label("",12);
            for(TextView text:new TextView[]{name,total}){
                text.setPadding(0,0,0,0);text.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
                text.setMaxLines(1);text.setEllipsize(TextUtils.TruncateAt.END);
            }
            name.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
            name.setAutoSizeTextTypeUniformWithConfiguration(12,17,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            addView(name,-1,h.dp(25));addView(total,-1,h.dp(20));
        }
    }
    public View getView(int pos,View recycled,ViewGroup parent){
        int group=groups.get(pos),color=Glass.mix(h.accent,colors[group],.32f);
        List<Apps.Entry> items=members.get(group);
        Card card=recycled instanceof Card?(Card)recycled:new Card();
        card.name.setText(names[group]);
        card.total.setText(items.size()==1?"1 app":items.size()+" apps");card.total.setTextColor(color);
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{(color&0xffffff)|0x42000000,(color&0xffffff)|0x12000000});
        bg.setCornerRadius(h.dp(24));bg.setStroke(1,(color&0xffffff)|0x42000000);card.setBackground(bg);
        for(int i=0;i<3;i++){
            ImageView icon=card.icons[i];
            icon.setVisibility(i<items.size()?View.VISIBLE:View.GONE);
            if(i<items.size())apps.bind(items.get(i),icon);
        }
        return card;
    }
}
