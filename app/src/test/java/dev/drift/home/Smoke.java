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
    app.getSharedPreferences("drift",0).edit().putBoolean("intro",true).commit();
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
 void idle() throws Exception {
    Library.io.submit(()->{}).get();
    Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
 }
}
