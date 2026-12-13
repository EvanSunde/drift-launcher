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
 void idle() throws Exception {
    Library.io.submit(()->{}).get();
    Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
 }
}
