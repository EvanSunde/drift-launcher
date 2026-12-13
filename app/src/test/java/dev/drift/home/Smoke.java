package dev.drift.home;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import android.graphics.*;
import android.content.*;
import android.database.*;
import android.net.Uri;
import android.provider.DocumentsContract;
import org.robolectric.shadows.ShadowContentResolver;
import java.util.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34, manifest=Config.NONE,qualifiers="w393dp-h850dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class Smoke {
 @Test public void folderSync(){
    Library l=new Library(RuntimeEnvironment.getApplication());
    Uri root=Uri.parse("content://drift.test/tree/pics");
    List<String> ids=new ArrayList<>(Arrays.asList("first.png","second.jpg"));
    ShadowContentResolver.registerProviderInternal("drift.test",new ContentProvider(){
        public boolean onCreate(){return true;}
        public Cursor query(Uri uri,String[] cols,String a,String[] b,String c){
            MatrixCursor rows=new MatrixCursor(cols);
            for(String id:ids)rows.addRow(new Object[]{id,"image/png"});
            rows.addRow(new Object[]{"doc.pdf","application/pdf"});
            return rows;
        }
        public Uri insert(Uri u,ContentValues v){return null;}
        public int delete(Uri u,String a,String[] b){return 0;}
        public int update(Uri u,ContentValues v,String a,String[] b){return 0;}
        public String getType(Uri u){return null;}
    });
    l.prefs.edit().putString("folder",root.toString()).apply();
    l.save("picked",Collections.singletonList("manual"));
    l.tick();
    assertEquals(3,l.list.size());
    assertEquals("manual",l.current);
    String first=l.list.get(1);
    l.step(0,first);
    ids.remove(0);
    l.tick();
    assertEquals(2,l.list.size());
    assertFalse(l.list.contains(first));
    assertEquals("manual",l.current);
    ids.add("new.jpg");
    l.tick();
    assertEquals(3,l.list.size());
 }

 @Test public void home() throws Exception {
    android.app.Application app=RuntimeEnvironment.getApplication();
    app.getSharedPreferences("drift",0).edit().putBoolean("intro",true).putBoolean("shuffle",false).commit();
    Home h=Robolectric.buildActivity(Home.class).setup().get();
    idle();
    assertEquals("Ember",h.current);
    h.move(1);idle();assertEquals("Lagoon",h.current);
    h.move(-1);idle();assertEquals("Ember",h.current);
    h.position(.6f);assertEquals(.6f,h.progress,.01);
    h.position(0);h.sky.replace(new Scene(h,"Ember",786,1700));h.sky.fade.end();
    Bitmap b=Bitmap.createBitmap(h.root.getWidth(),h.root.getHeight(),Bitmap.Config.ARGB_8888);
    h.root.draw(new Canvas(b));
    assertNotEquals(b.getPixel(8,8),b.getPixel(8,b.getHeight()-8));
    h.studio.show();h.studio.manage();h.studio.appearance();h.studio.interval();
 }
 @Test public void motionAndRecycledIcons() throws Exception {
    assertTrue(MotionRoot.target(.28f,3f));
    assertFalse(MotionRoot.target(.75f,-3f));
    assertEquals(.37f,MotionRoot.spring(.37f,1,2,0),.0001f);
    assertEquals(1,MotionRoot.spring(.37f,1,2,.435f),.003f);
    RuntimeEnvironment.getApplication().getSharedPreferences("drift",0).edit().putBoolean("intro",true).commit();
    Home h=Robolectric.buildActivity(Home.class).setup().get();
    Apps.worker.submit(()->{}).get();idle();
    Apps apps=h.apps;
    apps.all.clear();
    for(int i=0;i<120;i++){
        Apps.Entry entry=new Apps.Entry();
        entry.title=(char)('A'+i/5)+"pp "+i;
        entry.key="component"+i;
        entry.icon=Bitmap.createBitmap(42,42,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(entry.icon);
        Paint paint=new Paint();paint.setColor(Color.HSVToColor(new float[]{i*31%360,.56f,1}));
        c.drawCircle(21,21,20,paint);
        apps.all.add(entry);
    }
    apps.filter();apps.dock();
    android.view.View recycled=null;
    for(int i=0;i<240;i++){
        int row=i<120?i:239-i;
        recycled=apps.getView(row,recycled,apps.grid);
        android.widget.ImageView view=(android.widget.ImageView)((android.view.ViewGroup)recycled).getChildAt(0);
        assertSame(apps.all.get(row).icon,((android.graphics.drawable.BitmapDrawable)view.getDrawable()).getBitmap());
    }
    assertEquals(24,apps.index.letters.size());
    h.position(1);
    int w=h.root.getWidth(),height=h.root.getHeight();
    h.root.measure(android.view.View.MeasureSpec.makeMeasureSpec(w,1073741824),android.view.View.MeasureSpec.makeMeasureSpec(height,1073741824));
    h.root.layout(0,0,w,height);
    Bitmap b=Bitmap.createBitmap(w,height,Bitmap.Config.ARGB_8888);
    h.root.draw(new Canvas(b));
    if(Boolean.getBoolean("drift.preview"))try(java.io.FileOutputStream file=new java.io.FileOutputStream("drawer.png")){
        b.compress(Bitmap.CompressFormat.PNG,100,file);
    }
    apps.query.setText("Bpp");
    assertEquals(5,apps.getCount());
    apps.query.setText("");
    apps.pinned.performClick();
    assertEquals(4,apps.getCount());
    apps.menu(apps.all.get(0),recycled);
    apps.edit(apps.all.get(0));
    h.widgets.edit();
 }
 @Test public void skylineAndGesture() throws Exception {
    Bitmap photo=Bitmap.createBitmap(192,320,Bitmap.Config.ARGB_8888);
    Canvas canvas=new Canvas(photo);
    Paint paint=new Paint();paint.setColor(Color.WHITE);
    canvas.drawRect(0,0,192,144,paint);
    Ridge edge=new Ridge(photo);
    assertEquals(.45f,edge.level,.012f);
    RuntimeEnvironment.getApplication().getSharedPreferences("drift",0).edit().putBoolean("intro",true).commit();
    Home h=Robolectric.buildActivity(Home.class).setup().get();
    idle();
    int w=h.root.getWidth(),height=h.root.getHeight();
    for(int i=0;i<4;i++){
        android.view.MotionEvent event=android.view.MotionEvent.obtain(0,i*50,i==0?0:i==3?1:2,w*.5f,height*(.7f-i*.16f),0);
        h.root.dispatchTouchEvent(event);
        event.recycle();
    }
    h.slide.end();assertEquals(1,h.progress,.001f);
    h.prefs.edit().putBoolean("depth.Ember",true).apply();
    h.position(0);h.updateChip();assertTrue(h.depth);
    h.studio.appearance();
 }
 @Test public void categoriesAndPins() throws Exception {
    assertEquals(1,Categories.infer("WhatsApp","com.whatsapp",4));
    assertEquals(3,Categories.infer("YouTube Music","com.google.android.apps.youtube.music",2));
    assertEquals(5,Categories.infer("Sky","com.star",0));
    assertEquals(9,Categories.infer("Google Pay","com.example", -1));
    assertEquals(15,Categories.infer("Mystery","io.example",-1));
    RuntimeEnvironment.getApplication().getSharedPreferences("drift",0).edit().putBoolean("intro",true).commit();
    Home h=Robolectric.buildActivity(Home.class).setup().get();
    Apps.worker.submit(()->{}).get();idle();
    Apps apps=h.apps;
    apps.all.clear();
    for(int i=0;i<96;i++){
        Apps.Entry a=new Apps.Entry();
        a.title=(char)('A'+i/4)+"pp "+i;
        a.key="test"+i;a.category=i%16;
        a.icon=Bitmap.createBitmap(80,80,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(a.icon);
        Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
        ink.setColor(Color.HSVToColor(new float[]{i*41%360,.58f,.95f}));
        canvas.drawRoundRect(0,0,80,80,24,24,ink);
        ink.setColor(Color.WHITE);ink.setTextSize(40);ink.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(a.title.substring(0,1),40,54,ink);
        apps.all.add(a);
    }
    apps.categories.rebuild();apps.filter();apps.dock();h.position(0);
    if(h.sky.fade!=null)h.sky.fade.end();
    capture(h,"home3");
    h.position(1);apps.switchTab(1,-1);capture(h,"categories");
    assertEquals(16,apps.categories.getCount());
    apps.switchTab(1,0);
    assertEquals(6,apps.getCount());
    Apps.Entry first=apps.visible.get(0);
    h.prefs.edit().putInt("category."+first.key,5).apply();
    apps.categories.rebuild();apps.filter();
    assertEquals(5,apps.getCount());
    assertTrue(apps.back());
    apps.switchTab(0,-1);capture(h,"all");
    assertEquals(0,apps.index.getAlpha(),.01f);
    apps.index.onScrollStateChanged(apps.grid,1);
    apps.index.onScroll(apps.grid,12,16,96);
    assertEquals("D",apps.index.highlight);
    android.view.View dim=apps.getView(0,null,apps.grid);
    assertEquals(.38f,dim.getAlpha(),.01f);
    assertEquals(1,apps.getView(12,dim,apps.grid).getAlpha(),.01f);
    apps.index.scrolling=false;apps.index.hide.run();
    assertNull(apps.index.highlight);
    apps.index.onScrollStateChanged(apps.grid,0);
    apps.favorite(apps.all.get(7));apps.favorite(apps.all.get(8));
    apps.switchTab(2,-1);assertEquals(6,apps.getCount());
    apps.reorder(0,2);assertEquals(first,apps.pins().get(2));
    assertEquals(6,apps.favorites().size());
    apps.startSearch();apps.query.setText("Music");
    assertEquals(6,apps.getCount());apps.endSearch();
    apps.switchTab(0,-1);h.position(0);
    assertTrue(h.bottom.getBottom()<=h.root.getHeight());
    assertTrue(h.dock.getBottom()<=h.bottom.getTop());
    h.studio.show();h.modes.show();h.studio.style();
 }
 @Test @Config(qualifiers="w320dp-h568dp-xhdpi") public void compactLayout() throws Exception {
    categoriesAndPins();
 }
 void capture(Home h,String name) throws Exception{
    int w=h.root.getWidth(),height=h.root.getHeight();
    h.apps.panel.animate().cancel();h.apps.panel.setAlpha(1);h.apps.panel.setTranslationY(0);
    h.root.measure(android.view.View.MeasureSpec.makeMeasureSpec(w,1073741824),android.view.View.MeasureSpec.makeMeasureSpec(height,1073741824));
    h.root.layout(0,0,w,height);
    h.apps.updateIndicator(false);
    h.root.measure(android.view.View.MeasureSpec.makeMeasureSpec(w,1073741824),android.view.View.MeasureSpec.makeMeasureSpec(height,1073741824));
    h.root.layout(0,0,w,height);
    assertTrue(h.apps.navigation.getBottom()<=height);
    if(!Boolean.getBoolean("drift.preview"))return;
    Bitmap b=Bitmap.createBitmap(w,height,Bitmap.Config.ARGB_8888);
    h.root.draw(new Canvas(b));
    try(java.io.FileOutputStream file=new java.io.FileOutputStream(name+w+".png")){
        b.compress(Bitmap.CompressFormat.PNG,100,file);
    }
 }
 @Test public void modes(){
    Library l=new Library(RuntimeEnvironment.getApplication());
    l.prefs.edit().putString("pins","photos").putString("picked","[\"a\"]").apply();
    Modes.activate(l,1);
    l.prefs.edit().putString("pins","notes").putString("picked","[\"b\"]").apply();
    Modes.activate(l,0);
    assertEquals("photos",l.prefs.getString("pins",""));assertEquals("a",l.list.get(0));
    Modes.activate(l,1);
    assertEquals("notes",l.prefs.getString("pins",""));assertEquals("b",l.list.get(0));
    assertEquals(2,Modes.scheduled(l.prefs,2));
    assertEquals(0,Modes.scheduled(l.prefs,435));
    assertEquals(1,Modes.scheduled(l.prefs,800));
 }
 @Test public void commandAnswers(){
    assertEquals("26",Commands.answer("2 + (3*8)"));
    assertEquals("152.4 cm",Commands.answer("5 ft in cm"));
    assertEquals("3 hr",Commands.answer("180 min to hr"));
    assertNull(Commands.answer("3/0"));assertNull(Commands.answer("1+"));
    assertNull(Commands.answer("9 kg in km"));
 }
 @Test public void restorePlaylists(){
    Library l=new Library(RuntimeEnvironment.getApplication());
    l.save("picked",Arrays.asList("photo1","photo2","photo3"));
    l.save("excluded",Collections.singleton("photo2"));
    l.reload();l.step(0,"photo3");
    CollectionsSheet.snapshot(l.prefs,"Travel");
    l.save("picked",Arrays.asList("other","new"));l.reload();l.step(0,"other");
    CollectionsSheet.snapshot(l.prefs,"City");
    CollectionsSheet.restore(l,"Travel");
    assertEquals(Arrays.asList("photo1","photo3"),l.list);
    assertEquals("photo3",l.current);
    CollectionsSheet.restore(l,"City");assertEquals(Arrays.asList("other","new"),l.list);
 }
 @Test public void subjectSelection() throws Exception{
    int[] rgb=new int[Subject.N];
    Arrays.fill(rgb,Color.BLACK);
    for(int y=65;y<226;y++)for(int x=35;x<124;x++)rgb[y*Subject.W+x]=Color.WHITE;
    BitSet mask=Subject.segment(rgb,80,140);
    assertTrue(mask.get(120*Subject.W+81));assertFalse(mask.get(87*Subject.W+2));
    RuntimeEnvironment.getApplication().getSharedPreferences("drift",0).edit().putBoolean("intro",true).commit();
    Home h=Robolectric.buildActivity(Home.class).setup().get();
    idle();
    String id=h.current;
    h.prefs.edit().putString("mask."+id,android.util.Base64.encodeToString(mask.toByteArray(),android.util.Base64.NO_WRAP))
        .putBoolean("depth."+id,true).apply();
    h.updateChip();
    assertEquals(mask,Subject.load(h,id));
    assertNotNull(((Ridge.Clock)h.clock).mask);
    capture(h,"subject");
    new Subject(h,h.sky.shown).edit();
    h.studio.manage();h.studio.scratchpad();
 }
 @Test public void adaptiveMaskAndClock() throws Exception {
    RuntimeEnvironment.getApplication().getSharedPreferences("drift",0).edit().putBoolean("intro",true).commit();
    Home h=Robolectric.buildActivity(Home.class).setup().get();idle();
    Scene scene=h.sky.shown;
    if(h.sky.fade!=null)h.sky.fade.end();
    float[] samples=new float[160*288];
    assertNull(DepthEngine.confidence(java.nio.FloatBuffer.wrap(samples),160,288));
    for(int y=72;y<288;y++)for(int x=60;x<99;x++)samples[y*160+x]=1;
    samples[72*160+60]=.5f;
    Bitmap mask=DepthEngine.confidence(java.nio.FloatBuffer.wrap(samples),160,288);
    assertNotNull(mask);
    assertEquals(128,Color.alpha(mask.getPixel(60,72)),1);
    DepthEngine.cache.put(DepthEngine.key(scene),mask);
    h.prefs.edit().putBoolean("depth."+scene.id,true).apply();
    h.updateChip();assertEquals(3,h.design.shape);
    capture(h,"split");
    h.design.set("shape",2);h.design.set("size",82);h.design.set("face",2);h.design.set("tone",4);
    capture(h,"stack");
    h.move(1);idle();assertEquals(100,h.design.size);
    h.move(-1);idle();assertEquals(82,h.design.size);assertEquals(2,h.design.shape);
    h.design.editor();
    DepthEngine.cache.evictAll();
 }
 @Test public void shortSwipeAfterWobble() throws Exception{
    RuntimeEnvironment.getApplication().getSharedPreferences("drift",0).edit().putBoolean("intro",true).commit();
    Home h=Robolectric.buildActivity(Home.class).setup().get();idle();
    float start=h.root.getHeight()*.51f;
    int[] travel={0,14,-18,-65,-86};
    for(int i=0;i<travel.length;i++){
        android.view.MotionEvent e=android.view.MotionEvent.obtain(0,i*100,i==0?0:i==4?1:2,h.root.getWidth()*.5f,start+h.dp(travel[i]),0);
        h.root.dispatchTouchEvent(e);e.recycle();
    }
    assertNotNull(h.slide);h.slide.end();assertEquals(1,h.progress,.001f);
 }
 @Test public void shuffledQueuePersists(){
    android.content.Context context=RuntimeEnvironment.getApplication();
    Library l=new Library(context);
    Set<String> cycle=new HashSet<>();cycle.add(l.current);
    for(int i=0;i<2;i++){l=new Library(context);l.step(1,null);assertTrue(cycle.add(l.current));}
    String before=l.current;l.step(2,null);assertNotEquals(before,l.current);
    l.step(-1,null);assertEquals(before,l.current);
 }
 @Test public void themedIconReuseAndFallback() throws Exception {
    Home h=Robolectric.buildActivity(Home.class).setup().get();idle();
    Apps.Entry entry=new Apps.Entry();
    entry.icon=Bitmap.createBitmap(64,64,Bitmap.Config.ARGB_8888);
    entry.mono=Bitmap.createBitmap(64,64,Bitmap.Config.ALPHA_8);
    Canvas stamp=new Canvas(entry.mono);
    stamp.drawCircle(32,32,12,new Paint());
    android.widget.ImageView slot=new android.widget.ImageView(h);
    h.apps.bind(entry,slot);
    Apps.Themed drawable=(Apps.Themed)slot.getDrawable();
    Bitmap out=Bitmap.createBitmap(64,64,Bitmap.Config.ARGB_8888);
    drawable.setBounds(0,0,64,64);drawable.draw(new Canvas(out));
    assertEquals(h.ink,out.getPixel(32,32));assertEquals(h.accent,out.getPixel(16,32));
    entry.mono=Bitmap.createBitmap(64,64,Bitmap.Config.ALPHA_8);
    h.apps.bind(entry,slot);assertSame(drawable,slot.getDrawable());
    assertSame(entry.mono,drawable.mask);
    h.prefs.edit().putBoolean("themed",false).apply();
    h.apps.bind(entry,slot);assertSame(entry.icon,((android.graphics.drawable.BitmapDrawable)slot.getDrawable()).getBitmap());
 }
 @Test public void pinchOnClockDoesNotOpenDrawer() throws Exception{
    RuntimeEnvironment.getApplication().getSharedPreferences("drift",0).edit().putBoolean("intro",true).commit();
    Home h=Robolectric.buildActivity(Home.class).setup().get();idle();
    capture(h,"pinch");
    int[] xy=new int[2];h.clock.getLocationOnScreen(xy);
    android.view.MotionEvent.PointerProperties[] pointers=new android.view.MotionEvent.PointerProperties[2];
    android.view.MotionEvent.PointerCoords[] coords=new android.view.MotionEvent.PointerCoords[2];
    for(int i=0;i<2;i++){
        pointers[i]=new android.view.MotionEvent.PointerProperties();pointers[i].id=i;
        coords[i]=new android.view.MotionEvent.PointerCoords();
        coords[i].x=xy[0]+100+i*240;coords[i].y=xy[1]+h.clock.getHeight()/2;
    }
    int[] actions={0,261,2,262,1};
    for(int i=0;i<actions.length;i++){
        if(i==2)coords[1].x-=96;
        android.view.MotionEvent event=android.view.MotionEvent.obtain(0,20*i,actions[i],i==0||i==4?1:2,pointers,coords,0,0,1,1,0,0,android.view.InputDevice.SOURCE_TOUCHSCREEN,0);
        h.root.dispatchTouchEvent(event);event.recycle();
    }
    assertEquals(60,h.design.get("size",0));assertEquals(0,h.progress,.001);
 }
 @Test public void compactAppMenu() throws Exception {
    RuntimeEnvironment.getApplication().getSharedPreferences("drift",0).edit().putBoolean("intro",true).putBoolean("calm",true).commit();
    Home h=Robolectric.buildActivity(Home.class).setup().get();idle();
    Apps.Entry app=new Apps.Entry();app.key="example";app.title="Music";app.category=3;
    app.component=new ComponentName("example.music","Main");
    app.icon=Bitmap.createBitmap(96,96,Bitmap.Config.ARGB_8888);
    Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(0xff287ac5);
    new Canvas(app.icon).drawCircle(48,48,47,p);
    h.apps.menu(app,h.chip);
    android.app.Dialog dialog=org.robolectric.shadows.ShadowDialog.getLatestDialog();
    android.view.View content=dialog.findViewById(android.R.id.content);
    content.measure(android.view.View.MeasureSpec.makeMeasureSpec(h.dp(304),1073741824),
        android.view.View.MeasureSpec.makeMeasureSpec(h.dp(600),Integer.MIN_VALUE));
    int width=content.getMeasuredWidth(),height=content.getMeasuredHeight();
    content.layout(0,0,width,height);
    assertTrue(height>=h.dp(140)&&height<h.dp(230));
    if(Boolean.getBoolean("drift.preview"))try(java.io.FileOutputStream file=new java.io.FileOutputStream("menu.png")){
        Bitmap b=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
        content.draw(new Canvas(b));b.compress(Bitmap.CompressFormat.PNG,100,file);
    }
    dialog.dismiss();
    Playback.settings(h);
    assertFalse(h.player.listening);
 }
 void idle() throws Exception {
    Library.io.submit(()->{}).get();
    Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
 }
}
