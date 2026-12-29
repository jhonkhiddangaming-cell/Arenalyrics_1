package com.arenalyrics;
import java.util.List;
/** Finds a spot for a word: on screen, clear of HUD, hero and other words. Rects are {l,t,r,b}. */
public final class Placer {
    static final float[][] HUD={{0,0,1,.08f},{0,0,.19f,.29f},{.19f,0,.27f,.14f},{.93f,.08f,1,.5f},
        {0,.63f,.23f,1},{.4f,.77f,.7f,1},{.72f,.56f,1,1}};
    public static float[] hero(float x,float y,float w,float h){
        return new float[]{(x-.065f)*w,(y-.16f)*h,(x+.065f)*w,(y+.11f)*h};}
    public static boolean hit(float[] a,float[] b){return a[0]<b[2]&&b[0]<a[2]&&a[1]<b[3]&&b[1]<a[3];}
    public static float[] place(float tw,float th,float[] c,int seed,List<float[]> taken,float w,float h){
        float cx=c==null?.5f:c[0],cy=c==null?.35f:c[1];
        for(float ring=1;ring<2.6f;ring+=.3f) next: for(int k=0;k<12;k++){
            double a=seed*2.4+k*Math.PI/6;
            float x=cx*w+(float)Math.cos(a)*.12f*w*ring,y=cy*h+(float)Math.sin(a)*.2f*h*ring;
            float[] r={x-tw/2,y-th/2,x+tw/2,y+th/2};
            if(r[0]<0||r[1]<0||r[2]>w||r[3]>h||c!=null&&hit(r,hero(cx,cy,w,h))) continue;
            for(float[] z:HUD) if(hit(r,new float[]{z[0]*w,z[1]*h,z[2]*w,z[3]*h})) continue next;
            for(float[] o:taken) if(hit(r,o)) continue next;
            return r;
        }
        return null;
    }
}
