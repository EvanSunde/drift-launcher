package dev.drift.home;

import android.graphics.*;
import android.util.Base64;
import android.view.*;
import android.widget.*;
import java.util.Arrays;
import java.util.BitSet;

/** A tap seeds the subject. A second set of seeds at the perimeter marks background. */
final class Subject extends View {
    static final int W=160,H=288,N=W*H;
    final Home home;
    final Scene scene;
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    final int[] pixels=new int[N];
    BitSet area;
    Bitmap tint;
    int tool;
    float lastX,lastY;
    Subject(Home h,Scene sc){
        super(h);home=h;scene=sc;
        Bitmap small=Bitmap.createScaledBitmap(sc.image,W,H,true);
        small.getPixels(pixels,0,W,0,0,W,H);
        area=load(h,sc.id);
        Bitmap auto=DepthEngine.cache.get(DepthEngine.key(sc));
        if(area.isEmpty()&&auto!=null){
            Bitmap scaled=Bitmap.createScaledBitmap(auto,W,H,true);
            for(int i=0;i<N;i++)if(Color.alpha(scaled.getPixel(i%W,i/W))>=128)area.set(i);
        }
        if(area.isEmpty())area=segment(pixels,W/2,H*2/5);
        refresh();
    }
    static BitSet load(Home home,String id){
        String raw=home.prefs.getString("mask."+id,"");
        return raw.isEmpty()?new BitSet(N):BitSet.valueOf(Base64.decode(raw,Base64.NO_WRAP));
    }
    static int gap(int a,int b){
        return 3+Math.abs(Color.red(a)-Color.red(b))+Math.abs(Color.blue(a)-Color.blue(b))+Math.abs(Color.green(a)-Color.green(b));
    }
    static BitSet segment(int[] rgb,int x,int y){
        int[] near=new int[N],far=new int[N];
        Arrays.fill(near,1000000);Arrays.fill(far,1000000);
        for(int i=0;i<N;i++){
            int u=i%W,v=i/W;
            if(u==0||u==W-1||v==0||v==H-1)far[i]=0;
            if(Math.abs(u-x)<=2&&Math.abs(v-y)<=2)near[i]=0;
        }
        for(int pass=0;pass<6;pass++){
            int dir=pass%2==0?1:-1;
            for(int i=dir==1?0:N-1;i>=0&&i<N;i+=dir){
                int a=i-dir,b=i-W*dir;
                if(a>=0&&a<N&&i/W==a/W)relax(rgb,near,far,i,a);
                if(b>=0&&b<N)relax(rgb,near,far,i,b);
            }
        }
        BitSet mask=new BitSet(N);
        for(int i=0;i<N;i++)if(near[i]<far[i])mask.set(i);
        return mask;
    }
    static void relax(int[] rgb,int[] near,int[] far,int i,int j){
        int weight=gap(rgb[i],rgb[j]);
        near[i]=Math.min(near[i],near[j]+weight);
        far[i]=Math.min(far[i],far[j]+weight);
    }
    static Bitmap bitmap(BitSet bits,int color){
        int[] rgba=new int[N];
        for(int i=bits.nextSetBit(0);i>=0&&i<N;i=bits.nextSetBit(i+1))rgba[i]=color;
        return Bitmap.createBitmap(rgba,W,H,Bitmap.Config.ARGB_8888);
    }
    void refresh(){tint=bitmap(area,0x9100eaca);invalidate();}
    protected void onDraw(Canvas c){
        int width=getWidth(),height=getHeight();
        Rect box=new Rect(0,0,width,height);
        c.drawBitmap(scene.image,null,box,paint);c.drawBitmap(tint,null,box,paint);
    }
    public boolean onTouchEvent(MotionEvent e){
        int action=e.getActionMasked();
        getParent().requestDisallowInterceptTouchEvent(true);
        float x=e.getX()*W/getWidth(),y=e.getY()*H/getHeight();
        if(tool==0){
            if(action==MotionEvent.ACTION_UP){area=segment(pixels,(int)x,(int)y);refresh();}
            return true;
        }
        if(action==MotionEvent.ACTION_DOWN){lastX=x;lastY=y;}
        int steps=Math.max(1,(int)Math.hypot(x-lastX,y-lastY));
        for(int n=1;n<=steps;n++){
            int a=(int)(lastX+(x-lastX)*n/steps),b=(int)(lastY+(y-lastY)*n/steps);
            for(int v=Math.max(0,b-5);v<=Math.min(H-1,b+5);v++)
                for(int u=Math.max(0,a-5);u<=Math.min(W-1,a+5);u++)
                    if((u-a)*(u-a)+(v-b)*(v-b)<=25)area.set(v*W+u,tool==1);
        }
        lastX=x;lastY=y;refresh();return true;
    }
    void edit(){
        Studio.Sheet s=home.studio.new Sheet("Subject depth");
        s.note("Tap your subject. Paint or erase the highlighted area to put it in front of the clock.");
        int height=Math.min(home.dp(360),Math.round(home.root.getHeight()*.4f));
        height=Math.min(height,Math.round((home.root.getWidth()-home.dp(60))*scene.image.getHeight()/(float)scene.image.getWidth()));
        s.body.addView(this,Math.max(1,(int)(height*scene.image.getWidth()/(float)scene.image.getHeight())),height);
        LinearLayout row=home.stack(true);
        String[] names={"Detect","Paint","Erase"};
        for(int i=0;i<3;i++){
            int id=i;TextView choice=home.label(names[i],14);
            home.press(choice,()->{
                tool=id;
                for(int j=0;j<3;j++){
                    TextView label=(TextView)row.getChildAt(j);
                    label.setBackground(j==tool?home.pill(home.accent,22):null);
                    label.setTextColor(j==tool?home.ink:Color.WHITE);
                }
            });
            row.addView(choice,new LinearLayout.LayoutParams(0,home.dp(44),1));
        }
        row.getChildAt(0).performClick();
        s.body.addView(row,-1,home.dp(64));
        s.item("Apply to this wallpaper",()->{
            if(area.isEmpty()){home.say("No subject selected");return;}
            home.prefs.edit().putString("mask."+scene.id,Base64.encodeToString(area.toByteArray(),Base64.NO_WRAP))
                .putBoolean("depth."+scene.id,true).putBoolean("clock",true).apply();
            home.updateChip();
        });s.show();
    }
}
