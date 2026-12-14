package dev.drift.home;

import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.provider.CalendarContract;
import android.view.*;
import android.widget.*;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.nl.entityextraction.*;
import com.google.mlkit.nl.entityextraction.Entity;
import com.google.mlkit.nl.smartreply.*;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.*;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.util.*;
import java.util.concurrent.*;
import org.json.JSONArray;

/** User-initiated tools only. No background inbox, gallery or clipboard scanning. */
final class Assist {
    final Home h;
    static final int PICK=202;
    static final ExecutorService worker=Executors.newSingleThreadExecutor();
    int generation;
    Assist(Home h){this.h=h;}
    boolean enabled(){return h.prefs.getBoolean("tools",false);}
    void show(){
        Studio.Sheet s=h.studio.new Sheet("On device");
        boolean on=enabled();
        s.toggle("spark","ML Kit tools",on,()->{
            generation++;h.prefs.edit().putBoolean("tools",!on).apply();show();
        });
        if(on){
            s.row();
            s.tile("scan","Scan image",this::pick);
            s.tile("note","Find actions",()->analyze(h.prefs.getString("note",""),false));
            s.tile("reply","Replies",()->analyze(h.prefs.getString("note",""),true));
            s.line("search","Saved scans   ·   "+scans().size(),this::library);
        }
        s.note("Choose an image for text recognition or use your scratchpad for actions and English reply ideas. Models may download on first use. Replies are copied only.");
        if(!on&&!scans().isEmpty())s.line("remove","Clear saved scans",this::clear);
        s.show();
    }
    void clear(){h.prefs.edit().remove("scans").apply();h.apps.filter();h.say("Scans cleared");}
    List<String> scans(){
        List<String> list=new ArrayList<>();
        try{
            JSONArray a=new JSONArray(h.prefs.getString("scans","[]"));
            for(int i=0;i<a.length();i++)list.add(a.getString(i));
        }catch(Exception ignored){}
        return list;
    }
    void save(String text){
        List<String> list=scans();list.remove(text);list.add(0,text);
        if(list.size()>12)list.remove(list.size()-1);
        h.prefs.edit().putString("scans",new JSONArray(list).toString()).apply();
        h.say("Saved to launcher search");
    }
    void library(){
        Studio.Sheet s=h.studio.new Sheet("Saved scans");
        List<String> items=scans();
        if(items.isEmpty())s.note("Save text after scanning an image to find it in Search.");
        for(String line:items)s.line("note",line,()->result(line));
        if(!items.isEmpty())s.line("remove","Clear scans",this::clear);
        s.show();
    }
    boolean search(TextView v,String term){
        if(!enabled()||term.length()<2)return false;
        for(String text:scans()){
            int at=text.toLowerCase(Locale.ROOT).indexOf(term);
            if(at<0)continue;
            v.setText("Scan   ·   "+text.substring(Math.max(0,Math.min(text.length(),at-12))).replace('\n',' '));
            v.setBackground(h.pill(Glass.alpha(h.accent,42),18));
            v.setVisibility(View.VISIBLE);h.press(v,()->result(text));return true;
        }
        return false;
    }
    void pick(){
        try{h.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),PICK);}
        catch(RuntimeException e){h.say("No image picker available");}
    }
    void copy(String text){
        h.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Drift",text));h.say("Copied");
    }
    void result(String text){
        Studio.Sheet s=h.studio.new Sheet("Image text");
        s.row();s.tile("note","Copy",()->copy(text));s.tile("pin","Save",()->save(text));
        s.tile("spark","Actions",()->analyze(text,false));
        s.note(text);s.show();
    }
    interface Work {Runnable run() throws Exception;}
    void process(Work work){
        if(!enabled()){show();return;}
        int job=++generation;
        Studio.Sheet loading=h.studio.new Sheet("Working on device");
        ProgressBar progress=new ProgressBar(h);loading.body.addView(progress,-1,h.dp(44));
        loading.note("First use may need a model download.");
        loading.dialog.setOnCancelListener(d->generation++);loading.show();
        worker.execute(()->{
            Runnable output;
            try{output=work.run();}
            catch(Exception|LinkageError error){output=()->h.say("Could not process. Check the input and Google Play services, then retry online.");}
            Runnable done=output;
            h.main.post(()->{
                if(h.isDestroyed())return;
                loading.dialog.dismiss();
                if(h.active&&enabled()&&generation==job)done.run();
            });
        });
    }
    void scan(Uri uri){
        process(()->{
            Bitmap b=ImageDecoder.decodeBitmap(ImageDecoder.createSource(h.getContentResolver(),uri),(decoder,info,source)->{
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                int w=info.getSize().getWidth(),height=info.getSize().getHeight();
                float scale=Math.min(1,2200f/Math.max(w,height));
                decoder.setTargetSize(Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(height*scale)));
            });
            String found;
            TextRecognizer reader=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            try{found=Tasks.await(reader.process(InputImage.fromBitmap(b,0)),45,TimeUnit.SECONDS).getText().trim();}
            finally{reader.close();}
            String result=found.substring(0,Math.min(12000,found.length()));
            return ()->{if(result.isEmpty())h.say("No Latin text found");else result(result);};
        });
    }
    void analyze(String input,boolean replies){
        if(input.trim().isEmpty()){h.studio.scratchpad();return;}
        String text=input.substring(0,Math.min(input.length(),replies?800:12000));
        process(()->{
            if(replies){
                SmartReplyGenerator model=SmartReply.getClient();
                List<String> suggestions=new ArrayList<>();
                try{
                    TextMessage message=TextMessage.createForRemoteUser(text,System.currentTimeMillis(),"sender");
                    SmartReplySuggestionResult found=Tasks.await(model.suggestReplies(Collections.singletonList(message)),45,TimeUnit.SECONDS);
                    for(SmartReplySuggestion reply:found.getSuggestions())suggestions.add(reply.getText());
                }finally{model.close();}
                return ()->{
                    Studio.Sheet s=h.studio.new Sheet("Copy a reply");
                    for(String idea:suggestions)s.line("reply",idea,()->copy(idea));
                    if(suggestions.isEmpty())s.note("No suggestions for this message. Try a conversational message in English.");
                    s.show();
                };
            }
            EntityExtractor model=EntityExtraction.getClient(new EntityExtractorOptions.Builder(EntityExtractorOptions.ENGLISH).build());
            List<EntityAnnotation> found;
            try{
                Tasks.await(model.downloadModelIfNeeded(),120,TimeUnit.SECONDS);
                found=Tasks.await(model.annotate(text),30,TimeUnit.SECONDS);
            }finally{model.close();}
            return ()->actions(found);
        });
    }
    void actions(List<EntityAnnotation> annotations){
        Studio.Sheet s=h.studio.new Sheet("Suggested actions");
        int n=0;
        for(EntityAnnotation a:annotations){
            String value=a.getAnnotatedText();
            if(a.getEntities().isEmpty())continue;
            Entity e=a.getEntities().get(0);
            Intent action;String label;
            switch(e.getType()){
                case Entity.TYPE_PHONE:label="Dial";action=new Intent(Intent.ACTION_DIAL,Uri.fromParts("tel",value,null));break;
                case Entity.TYPE_EMAIL:label="Email";action=new Intent(Intent.ACTION_SENDTO,Uri.fromParts("mailto",value,null));break;
                case Entity.TYPE_ADDRESS:label="Map";action=new Intent(Intent.ACTION_VIEW,Uri.parse("geo:0,0?q="+Uri.encode(value)));break;
                case Entity.TYPE_URL:
                    Uri url=Uri.parse(value.contains("://")?value:"https://"+value);
                    if(!"http".equals(url.getScheme())&&!"https".equals(url.getScheme()))continue;
                    label="Open";action=new Intent(Intent.ACTION_VIEW,url);break;
                case Entity.TYPE_DATE_TIME:
                    label="Calendar";action=new Intent(Intent.ACTION_INSERT,CalendarContract.Events.CONTENT_URI)
                        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME,e.asDateTimeEntity().getTimestampMillis());break;
                default:continue;
            }
            s.line("right",label+"   ·   "+value,()->h.open(action));
            if(++n>=12)break;
        }
        if(n==0)s.note("No dates, addresses, phone numbers, email or web links found.");
        s.show();
    }
}
