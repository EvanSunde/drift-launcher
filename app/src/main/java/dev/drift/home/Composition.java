package dev.drift.home;

import android.graphics.*;

/** A small analysis of the actual home crop. The expensive sampling happens at decode time. */
final class Composition {
    static final int W=48,H=84;
    final int[] pixels=new int[W*H];
    final float[] light=new float[W*H],detail=new float[W*H];
    final int accent,ink,secondary;
    static float clamp(float a,float min,float max){return Math.min(max,Math.max(min,a));}
    Composition(Bitmap crop){
        Bitmap.createScaledBitmap(crop,W,H,true).getPixels(pixels,0,W,0,0,W,H);
        float[] hsv=new float[3],weight=new float[24],sat=new float[24],hues=new float[24];
        int best=0,alt=-1;
        for(int i=0;i<pixels.length;i++){
            int p=pixels[i];
            float l=light[i]=Color.luminance(p);
            detail[i]=Math.min(1,3*((i>=W?Math.abs(light[i-W]-l):0)+(i%W>0?Math.abs(light[i-1]-l):0)));
            Color.colorToHSV(p,hsv);
            int bin=Math.min(23,(int)(hsv[0]/15));
            float w=(.05f+hsv[1])*(.02f+hsv[2])*(.08f+hsv[1]);
            weight[bin]+=w;sat[bin]+=hsv[1]*w;hues[bin]+=hsv[0]*w;
            if(weight[bin]>weight[best])best=bin;
        }
        for(int i=0;i<24;i++)if(Math.abs(i-best)>2&&Math.abs(i-best)<22&&(alt<0||weight[i]>weight[alt]))alt=i;
        float h=hues[best]/weight[best],s=sat[best]/weight[best];
        accent=Color.HSVToColor(new float[]{h,Math.min(.57f,s*.78f),1});
        ink=Color.HSVToColor(new float[]{h,Math.min(.61f,s*.85f),.145f});
        secondary=weight[alt]<weight[best]*.05f?Glass.mix(accent,Color.WHITE,.45f):
            Color.HSVToColor(new float[]{hues[alt]/weight[alt],Math.min(.55f,sat[alt]/weight[alt]*.75f),1});
    }

    static final class Fit {
        int shape=1;
        float x=.5f,y=.23f,width=.92f,left=.2f,right=.8f,tilt,energy,luma,splitWidth=.38f;
        int local;
    }
    Fit expressive(Bitmap mask,Fit base){
        Fit f=new Fit();f.shape=base.shape;f.x=base.x;f.y=base.y;f.width=base.width;
        f.energy=base.energy;f.luma=base.luma;f.local=base.local;
        f.left=base.left;f.right=base.right;f.splitWidth=base.splitWidth;f.tilt=base.tilt;
        if(mask==null){
            f.y=clamp(.27f+(base.y-.21f)*.55f,.22f,.38f);
            f.width=.96f;return f;
        }
        // Only the upper silhouette competes with the digits. A wide coat or
        // mountain base should not hide the open space on either side of the peak.
        int[] pixels=new int[W*H];
        Bitmap.createScaledBitmap(mask,W,H,true).getPixels(pixels,0,W,0,0,W,H);
        int top=H,l=W,r=-1,leftSum=0,rightSum=0;
        for(int y=5;y<44;y++){
            int first=W,last=-1;
            for(int x=0;x<W;x++)if(Color.alpha(pixels[y*W+x])>120){
                first=Math.min(first,x);last=x;
            }
            if(last-first<1)continue;
            if(top==H)top=y;
            if(y-top>9)break;
            l=Math.min(l,first);r=Math.max(r,last);
            if(first<W/2)leftSum+=W/2-first;
            if(last>=W/2)rightSum+=last-W/2;
        }
        if(top==H)return f;
        float start=l/(float)W,end=(r+1)/(float)W;
        if(start>.21f&&end<.79f&&start<.60f&&end>.40f){
            f.shape=3;f.left=clamp(start*.52f,.14f,.29f);f.right=clamp(1-(1-end)*.52f,.71f,.86f);
            f.splitWidth=clamp(Math.min(start,1-end)+.048f,.27f,.44f);
            f.tilt=clamp((rightSum-leftSum)/320f,-.115f,.115f);
            f.y=clamp((top+5)/84f,.18f,.43f);
        }else if(start>.5f||end<.5f){
            f.shape=2;f.x=start>.5f?start*.47f:end+(1-end)*.54f;
            f.width=clamp(Math.max(start,1-end),.4f,.64f);
            f.y=clamp((top+8)/84f,.23f,.42f);
        }else{
            f.shape=1;f.x=.5f;f.width=.97f;
            f.y=clamp((top-1)/84f,.17f,.4f);
        }
        return f;
    }
    Fit fit(Bitmap mask){
        Fit f=new Fit();
        int[] subject=new int[pixels.length];
        if(mask!=null)Bitmap.createScaledBitmap(mask,W,H,true).getPixels(subject,0,W,0,0,W,H);
        int min=W,max=-1,count=0,top=H;
        for(int y=8;y<45;y++)for(int x=0;x<W;x++)if(Color.alpha(subject[y*W+x])>115){
            min=Math.min(min,x);max=Math.max(max,x);top=Math.min(top,y);count++;
        }
        float l=min/(float)W,r=(max+1)/(float)W;
        boolean split=count>34&&l>.235f&&r<.765f&&r-l<.49f;
        boolean side=count>66&&Math.max(l,1-r)>.34f&&!split;
        // Search many continuous positions and sizes. Charge the most for covered strokes,
        // then for busy edges, low contrast and distance from the subject boundary.
        float best=Float.MAX_VALUE;
        for(int cy=14;cy<=35;cy++){
            for(int width=split?17:side?18:30;width<=(split?17:side?26:44);width+=2){
                int half=side?Math.round(.65f*width):6;
                if(cy-half<7)continue;
                for(int cx=split?24:width/2+2;cx<=(split?24:W-2-width/2);cx++){
                    float busy=0,covered=0,bright=0,variance=0,lBusy=0,rBusy=0;
                    int n=0;
                    for(int y=cy-half;y<cy+half;y+=2)for(int x=split?2:cx-width/2;x<(split?46:cx+width/2);x+=2){
                        if(split&&x>min&&x<max)continue;
                        int i=y*W+x;
                        busy+=detail[i];covered+=Color.alpha(subject[i])/255f;
                        bright+=light[i];variance+=light[i]*light[i];
                        if(x<cx)lBusy+=detail[i];else rBusy+=detail[i];
                        n++;
                    }
                    float energy=busy/n,lum=bright/n;
                    float preferred=count>34?clamp(top+(split||side?4:-4),16,31):18;
                    float cost=energy*1.35f+covered/n*3+Math.max(0,variance/n-lum*lum)*2+
                        Math.abs(cy-preferred)*.015f+Math.abs(cx-24)*.005f-width*.008f;
                    if(cost>=best)continue;
                    best=cost;
                    f.x=cx/(float)W;f.y=cy/(float)H;f.width=width/(float)W;
                    f.shape=split?3:side?2:1;f.energy=energy;f.luma=lum;
                    f.local=pixels[cy*W+cx];
                    if(split){
                        f.left=clamp(l*.5f,.14f,.29f);f.right=clamp((1+r)*.5f,.71f,.86f);
                        f.splitWidth=clamp(Math.min(l,1-r)-.015f,.23f,.41f);
                        f.tilt=clamp((rBusy-lBusy)/n,-.12f,.12f);
                        f.local=pixels[cy*W+Math.round(W*f.left)];
                    }
                }
            }
        }
        return f;
    }
}
