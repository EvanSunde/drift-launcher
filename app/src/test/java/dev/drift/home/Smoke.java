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
    apps.jumpTab.performClick();
    assertEquals(24,apps.pad.groups.size());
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
    assertEquals(4,apps.pins().size());
    apps.switchTab(2,-1);assertEquals(24,apps.pad.groups.size());
    apps.reorder(0,2);assertEquals(first,apps.pins().get(2));
    assertFalse(apps.pins().contains(apps.all.get(8)));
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
    h.apps.panel.animate().cancel();h.apps.panel.setAlpha(1);h.apps.panel.setTranslationY(0);h.apps.panel.setTranslationX(0);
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
    assertEquals(h.ink,out.getPixel(32,32));assertEquals(h.accent,drawable.glass.accent);assertTrue(Color.alpha(out.getPixel(16,32))>185);
    assertTrue(Color.alpha(out.getPixel(2,32))<Color.alpha(out.getPixel(16,32)));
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
 Home fixture() throws Exception{
    RuntimeEnvironment.getApplication().getSharedPreferences("drift",0).edit().putBoolean("intro",true)
        .putBoolean("calm",true).putString("pins","fake0|fake1|fake2|fake3").commit();
    Home h=Robolectric.buildActivity(Home.class).setup().get();
    Apps.worker.submit(()->{}).get();idle();
    if(h.sky.fade!=null)h.sky.fade.end();
    h.apps.all.clear();
    for(int i=0;i<60;i++){
        Apps.Entry e=new Apps.Entry();e.title=(char)('A'+i/3)+"pp "+i;e.key="fake"+i;e.category=i%8;
        e.component=new ComponentName("test."+i,"Main");
        e.icon=Bitmap.createBitmap(64,64,Bitmap.Config.ARGB_8888);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(Color.HSVToColor(new float[]{i*49%360,.55f,1}));
        new Canvas(e.icon).drawCircle(32,32,31,p);
        e.mono=Bitmap.createBitmap(64,64,Bitmap.Config.ALPHA_8);
        p.setColor(Color.WHITE);p.setTextSize(34);p.setTextAlign(Paint.Align.CENTER);
        new Canvas(e.mono).drawText(e.title.substring(0,1),32,44,p);
        h.apps.all.add(e);
    }
    h.apps.categories.rebuild();h.apps.filter();h.apps.dock();return h;
 }
 void touch(android.view.View target,int action,int x,int y,long t){
    android.view.MotionEvent e=android.view.MotionEvent.obtain(0,t,action,x,y,0);
    target.dispatchTouchEvent(e);e.recycle();
 }
 @Test public void glidingCommitsOnlyOnRelease() throws Exception{
    Home h=fixture();h.position(1);capture(h,"glide");
    Glide grid=h.apps.grid;
    android.view.View cell=grid.getChildAt(12);
    int x=cell.getLeft()+cell.getWidth()/2,y=cell.getTop()+cell.getHeight()/2;
    touch(grid,0,x,y,0);assertEquals("E",h.apps.index.highlight);
    touch(grid,2,x+cell.getWidth()*2,y,55);
    assertTrue(grid.select);assertEquals("fake14",grid.choice.key);
    assertNull(Shadows.shadowOf(h).getNextStartedActivity());
    touch(grid,3,x,y,65);assertNull(Shadows.shadowOf(h).getNextStartedActivity());
    touch(grid,0,x,y,100);touch(grid,2,x+cell.getWidth()*2,y,140);
    touch(grid,1,x+cell.getWidth()*2,y,175);
    Intent opened=Shadows.shadowOf(h).getNextStartedActivity();
    assertNotNull(opened);assertEquals("test.14",opened.getComponent().getPackageName());
    assertEquals(1,h.progress,.001f);h.apps.resetAfterLaunch();assertEquals(0,h.progress,.001f);
 }
 @Test public void verticalDragNeverLaunches() throws Exception {
    Home h=fixture();h.position(1);capture(h,"scroll");
    Glide grid=h.apps.grid;
    touch(grid,0,90,700,0);touch(grid,2,90,520,60);
    touch(grid,2,390,450,90);touch(grid,1,390,340,140);
    assertNull(Shadows.shadowOf(h).getNextStartedActivity());
 }
 @Test public void photoDrivesCompositionAndCutout() throws Exception{
    Bitmap image=Bitmap.createBitmap(144,252,Bitmap.Config.ARGB_8888);
    image.eraseColor(Color.rgb(20,190,115));Composition green=new Composition(image);
    image.eraseColor(Color.rgb(200,68,47));Composition red=new Composition(image);
    assertTrue(Color.green(green.accent)>Color.red(green.accent));
    assertTrue(Color.green(red.accent)<Color.red(red.accent));
    Bitmap mask=Bitmap.createBitmap(144,252,Bitmap.Config.ARGB_8888);
    new Canvas(mask).drawRect(0,60,72,252,new Paint());
    Composition.Fit right=green.fit(mask);assertEquals(2,right.shape);assertTrue(right.x>.5f);
    Home h=fixture();
    Bitmap layer=DepthPlane.cut(h.sky.shown,mask);
    assertEquals(0,Color.alpha(layer.getPixel(layer.getWidth()-1,layer.getHeight()-1)));
    assertEquals(255,Color.alpha(layer.getPixel(2,layer.getHeight()-1)));
    DepthEngine.cache.put(DepthEngine.key(h.sky.shown),mask);
    h.prefs.edit().putBoolean("depth."+h.current,true).apply();
    h.updateChip();idle();if(h.plane.fade!=null)h.plane.fade.end();
    capture(h,"flow");h.position(.56f);capture(h,"midway");h.position(1);capture(h,"layer");
    DepthEngine.cache.evictAll();
 }
 @Test public void suggestionsAndManualControl() throws Exception{
    Home h=fixture();assertTrue(h.deck.picks(false).isEmpty());
    Apps.Entry a=h.apps.all.get(9);
    h.prefs.edit().putBoolean("learn",true).putInt(h.apps.bucket(a),5).putLong("lastUsed."+a.key,System.currentTimeMillis()).apply();
    h.deck.refresh();assertEquals("",h.deck.page);assertTrue(h.deck.rail.isShown());assertSame(a,h.deck.picks(false).get(0).app);
    h.prefs.edit().putBoolean("skip."+a.key,true).apply();assertTrue(h.deck.picks(false).isEmpty());
    h.deck.headset=true;h.deck.refresh();assertEquals("Headphones",h.deck.picks(false).get(0).reason);
    capture(h,"headphones");
    h.prefs.edit().putBoolean("stack",false).apply();h.deck.refresh();
    assertEquals(android.view.View.GONE,h.deck.extra.getVisibility());
 }
 @Test public void folderAndScanManagement() throws Exception{
    Home h=fixture();Apps.Entry e=h.apps.all.get(0);
    h.prefs.edit().putInt("autoGroup."+e.key,3).putStringSet("folder."+e.key,Collections.singleton("fake9")).apply();
    assertTrue(h.folders.members(e).contains("fake11"));assertTrue(h.folders.members(e).contains("fake9"));
    h.prefs.edit().putInt("category.fake11",4).apply();h.apps.categories.rebuild();
    assertFalse(h.folders.members(e).contains("fake11"));assertTrue(h.folders.members(e).contains("fake9"));
    h.assist.save("Remember the blue notebook");
    assertFalse(h.assist.search(h.apps.command,"blue"));
    h.prefs.edit().putBoolean("tools",true).apply();assertTrue(h.assist.search(h.apps.command,"blue"));
    h.assist.clear();assertFalse(h.assist.search(h.apps.command,"blue"));
    h.folders.open(e);h.folders.choose(e);h.folders.choose(null);h.studio.gestures();h.studio.layout();
    h.studio.show();sheetShot(h,"studio5");
 }
 void sheetShot(Home h,String name) throws Exception {
    android.app.Dialog dialog=org.robolectric.shadows.ShadowDialog.getLatestDialog();
    android.view.View content=dialog.findViewById(android.R.id.content);
    content.measure(android.view.View.MeasureSpec.makeMeasureSpec(h.dp(360),1073741824),
        android.view.View.MeasureSpec.makeMeasureSpec(h.dp(h.finder.showing()?352:720),h.finder.showing()?1073741824:Integer.MIN_VALUE));
    int width=content.getMeasuredWidth(),height=content.getMeasuredHeight();
    content.layout(0,0,width,height);
    if(Boolean.getBoolean("drift.preview"))try(java.io.FileOutputStream file=new java.io.FileOutputStream(name+".png")){
        Bitmap b=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);content.draw(new Canvas(b));
        b.compress(Bitmap.CompressFormat.PNG,100,file);
    }
 }
 @Test public void holdAndSlideAction() throws Exception{
    Home h=fixture();MotionRoot root=(MotionRoot)h.root;
    int[] calls={0};
    Studio.Sheet s=h.studio.new Sheet("Actions");s.row();s.tile("clock","Alarm",()->calls[0]++);
    s.present(h.chip);sheetShot(h,"action");root.follow(s);
    android.view.View v=s.actions.getChildAt(0);
    int[] loc=new int[2];v.getLocationOnScreen(loc);
    int x=loc[0]+v.getWidth()/2,y=loc[1]+v.getHeight()/2;
    touch(root,2,x,y,50);assertEquals(0,calls[0]);
    touch(root,1,x,y,80);assertEquals(1,calls[0]);
 }
 @Test public void agendaNeedsPermissionAndCanBeHidden() throws Exception{
    Home h=fixture();
    assertFalse(h.agenda.enabled());
    Shadows.shadowOf((android.app.Application)h.getApplication()).grantPermissions(android.Manifest.permission.READ_CALENDAR);
    h.prefs.edit().putBoolean("agenda",true).apply();
    h.agenda.start=System.currentTimeMillis()+300000;h.agenda.title="Meeting";h.deck.refresh();
    assertEquals("Calendar",h.deck.page);
    h.agenda.set(false);
    assertNull(h.agenda.title);assertNotEquals("Calendar",h.deck.page);
 }
 @Test public void routinesAndWidgetManager() throws Exception{
    Home h=fixture();
    Apps.Entry a=h.apps.all.get(16),b=h.apps.all.get(17);
    h.prefs.edit().putBoolean("learn",true).putLong("lastUsed."+b.key,System.currentTimeMillis()).apply();
    for(int i=0;i<2;i++){h.deck.learnNext(a);h.deck.learnNext(b);}
    h.deck.learnNext(a);
    assertEquals("Usually next",h.deck.picks(false).get(0).reason);
    h.prefs.edit().putBoolean("learn",false).apply();assertTrue(h.deck.picks(false).isEmpty());
    h.widgets.ids.add(744);h.widgets.ids.add(812);h.widgets.render();h.widgets.edit();
    assertEquals("Widgets",h.deck.page);
    h.widgets.resize(1,"Calendar");
    h.design.editor(1);sheetShot(h,"type5");h.design.editor(2);sheetShot(h,"color5");
 }
 @Test public void homeSearchStaysOnHome() throws Exception {
    Home h=fixture();
    assertEquals(100,HomeSearch.score(HomeSearch.normalize("Café"),"cafe"));
    assertTrue(HomeSearch.score("adobe acrobat","aa")>0);
    assertTrue(HomeSearch.score("instagram","instg")>0);
    ((android.view.View)h.search.getParent()).performClick();
    assertTrue(h.finder.showing());assertEquals(0,h.progress,.001f);
    sheetShot(h,"search6");h.finder.input.setText("bpp");
    assertEquals("",h.apps.query.getText().toString());
    assertNotNull(h.finder.enter);sheetShot(h,"results6");
    h.finder.input.setText("52*7");assertTrue(h.finder.action.getText().toString().contains("364"));
    h.finder.dismiss();assertEquals(0,h.progress,.001f);
 }
 @Test public void bottomDockPagesAndCloses() throws Exception {
    Home h=fixture();h.position(1);capture(h,"all6");
    int[] at=new int[2];h.apps.navigation.getLocationInWindow(at);
    int x=at[0]+h.dp(155),y=at[1]+h.dp(24);
    assertEquals(1,MotionRoot.section(0,-20,-2300,786));
    assertEquals(0,MotionRoot.section(0,95,1300,786));
    touch(h.root,0,x,y,0);touch(h.root,2,x-h.dp(44),y,40);
    touch(h.root,1,x-h.dp(110),y,75);
    assertEquals(2,h.apps.tab);
    assertEquals(0,h.apps.panel.getTranslationX(),.001f);
    capture(h,"jump6");
    h.apps.pad.jump("E");assertEquals(0,h.apps.tab);
    assertEquals("E",h.apps.index.highlight);
    h.apps.grid.setSelection(45);capture(h,"down6");
    touch(h.root,0,x,y,120);touch(h.root,2,x,y-h.dp(38),150);touch(h.root,1,x,y-h.dp(95),200);
    assertNotNull(h.slide);h.slide.end();assertEquals(0,h.progress,.001f);
 }
 @Test public void reachableRailUsesAllLetters() throws Exception {
    Home h=fixture();h.position(1);capture(h,"rail6");
    Apps.Index rail=h.apps.index;
    assertTrue(rail.getHeight()<h.apps.panel.getHeight()*.58f);
    assertTrue(rail.getTop()>0);
    assertEquals(0,rail.section(10));
    assertEquals(19,rail.section(rail.getHeight()-2));
    touch(rail,0,10,rail.getHeight()-2,0);assertEquals("T",rail.highlight);
    touch(rail,2,10,6,150);assertEquals("A",rail.highlight);
    touch(rail,1,10,6,220);assertFalse(rail.scrubbing);
    h.prefs.edit().putBoolean("leftRail",true).apply();h.apps.rail();capture(h,"left6");assertEquals(0,rail.getLeft());
 }
 @Test public void clockPresenceAndGlassPalette() throws Exception {
    Home h=fixture();h.position(0);
    for(int i=0;i<3;i++){
        h.prefs.edit().putInt("clockPresence",i).apply();h.placeTime();
        capture(h,"clock6"+i);assertEquals(i,h.design.presence);
        assertTrue(h.clock.getBottom()<=h.dock.getTop());
    }
    checkPalette(h);
    h.design.editor();sheetShot(h,"clockdesign6");
    h.studio.style();sheetShot(h,"style6");
 }
 void checkPalette(Home h){
    Apps.Entry e=h.apps.all.get(0);e.hue=Color.CYAN;
    android.widget.ImageView v=new android.widget.ImageView(h);
    h.apps.bind(e,v);assertEquals(h.accent,e.glass.color);
    h.prefs.edit().putBoolean("appGlow",true).apply();h.apps.bind(e,v);
    assertEquals(Color.CYAN,e.glass.color);assertEquals(h.accent,e.glass.accent);
 }
 @Test public void cacheAndCrownComposition() throws Exception {
    Home h=fixture();
    Bitmap mask=Bitmap.createBitmap(192,336,Bitmap.Config.ARGB_8888);
    Canvas canvas=new Canvas(mask);Paint p=new Paint();p.setColor(Color.BLACK);
    canvas.drawCircle(96,98,34,p);canvas.drawRect(0,142,192,336,p);
    Scene scene=h.sky.shown;assertSame(scene,Wall.latest);
    DepthEngine.cache.put(DepthEngine.key(scene),mask);
    h.prefs.edit().putBoolean("depth."+scene.id,true).putInt("clockPresence",2).apply();
    h.updateChip();assertEquals(3,h.design.shape);
    assertTrue(h.plane.profile[12]>h.plane.profile[1]);
    capture(h,"crown6");h.position(.53f);capture(h,"contour6");DepthEngine.cache.evictAll();
 }
 @Test public void shelfAndFlicks() throws Exception {
    Home h=fixture();capture(h,"before6");
    assertTrue(MotionRoot.decide(1,.98f,-4,-4,200));
    assertTrue(MotionRoot.decide(1,.9f,-.1f,-20,200));
    assertFalse(MotionRoot.decide(1,.9f,-3,-20,200));
    assertTrue(MotionRoot.decide(0,.1f,3,20,200));
    int y=h.root.getHeight()/2;
    touch(h.root,0,110,y,0);touch(h.root,2,230,y,44);touch(h.root,2,450,y,80);touch(h.root,1,550,y,110);
    assertEquals(1,h.shelf.progress,.001f);capture(h,"shelf6");
    h.onBackPressed();assertEquals(0,h.shelf.progress,.001f);
    h.position(1);capture(h,"opened6");
    int[] loc=new int[2];h.apps.navigation.getLocationInWindow(loc);
    touch(h.root,0,loc[0]+100,loc[1]+38,400);
    assertEquals(1,h.progress,.001f);
    touch(h.root,1,loc[0]+100,loc[1]+38,490);assertEquals(1,h.progress,.001f);
 }
 @Test public void letterLanding() throws Exception {
    Home h=fixture();h.position(1);capture(h,"land6");
    h.apps.index.jump(12);capture(h,"landM6");
    Glide grid=h.apps.grid;
    android.view.View target=grid.getChildAt(36-grid.getFirstVisiblePosition());
    assertNotNull(target);assertTrue(target.getTop()>grid.getHeight()*.35f);
    h.apps.index.jump(19);capture(h,"landLast6");assertEquals(59,grid.getLastVisiblePosition());
    h.apps.index.jump(0);capture(h,"landFirst6");assertEquals(0,grid.getFirstVisiblePosition());
    h.apps.switchTab(2,-1);capture(h,"pad6");h.apps.pad.jump("M");capture(h,"padM6");
    assertNotNull(grid.getChildAt(36-grid.getFirstVisiblePosition()));
 }
 @Test public void surroundingsAndSkip() throws Exception {
    Home h=fixture();Signals signals=h.deck.signals;
    h.prefs.edit().putBoolean("learn",true).putBoolean("surroundings",true).apply();
    signals.motion="moving";signals.light="bright";
    for(int i=4;i<18;i++){
        Apps.Entry a=h.apps.all.get(i);
        h.prefs.edit().putLong("lastUsed."+a.key,System.currentTimeMillis()).apply();
        signals.record(a.key);signals.record(a.key);
    }
    signals.record("notes");signals.record("notes");assertTrue(signals.notes());
    assertTrue(signals.buckets().contains("bright"));
    assertEquals(14,h.deck.picks(false).size());
    h.deck.refresh();capture(h,"predict6");
    h.finder.show();sheetShot(h,"smartsearch6");h.finder.dismiss();
    h.prefs.edit().putBoolean("learn",false).apply();
    assertTrue(h.deck.picks(false).isEmpty());assertFalse(signals.notes());
 }
 @Test @Config(qualifiers="w320dp-h568dp-xhdpi") public void compactGestureSurfaces() throws Exception {
    Home h=fixture();h.prefs.edit().putInt("clockPresence",2).apply();h.placeTime();capture(h,"tinyClock6");
    h.position(1);h.apps.switchTab(2,-1);capture(h,"tinyJump6");
    assertTrue(h.apps.pad.keys.getBottom()<=h.apps.pad.getHeight());
    h.position(0);h.shelf.position(1);capture(h,"tinyShelf6");h.shelf.finish();
    h.finder.show();sheetShot(h,"tinySearch6");
    android.view.View grip=h.finder.sheet.getChildAt(0);
    touch(grip,0,100,15,0);assertTrue(h.finder.showing());
    touch(grip,2,100,18,90);assertTrue(h.finder.showing());
    touch(grip,2,100,140,160);touch(grip,1,100,290,200);assertFalse(h.finder.showing());
 }
 @Test public void changingSceneAndUnlock() throws Exception {
    Home h=fixture();Scene original=h.sky.shown;
    h.prefs.edit().putBoolean("calm",false).apply();
    Bitmap mask=Bitmap.createBitmap(160,280,Bitmap.Config.ARGB_8888);
    new Canvas(mask).drawCircle(92,114,45,new Paint());
    DepthEngine.cache.put(DepthEngine.key(original),mask);
    h.prefs.edit().putBoolean("depth."+original.id,true).apply();
    h.updateChip();idle();if(h.plane.fade!=null)h.plane.fade.end();
    assertNotNull(h.plane.plate);h.sky.replace(new Scene(h,Library.art.get(1),393,850));
    h.sky.fade.setCurrentFraction(.5f);assertNotNull(h.sky.outgoing);capture(h,"switch6");
    h.sky.fade.end();assertNull(h.sky.old);assertNull(h.sky.outgoing);
    h.screen.onReceive(h,new Intent(Intent.ACTION_SCREEN_OFF));assertTrue(h.waitingForUnlock);
    h.wake=.7f;capture(h,"wake6");h.wake=0;DepthEngine.cache.evictAll();
 }
 void idle() throws Exception {
    Library.io.submit(()->{}).get();
    Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
 }
}
