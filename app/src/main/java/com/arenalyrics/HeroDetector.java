package com.arenalyrics;
/** Finds the player's green health bar. Input: ARGB frame about 960 px wide. */
public final class HeroDetector {
    static boolean green(int c){int r=c>>16&255,g=c>>8&255,b=c&255;
        return g>140 && b*10<g*3 && r*4>g && r*10<g*7;}
    /** Returns {x,y} just under the bar at the hero's body, or null. */
    public static float[] find(int[] p,int w,int h){
        boolean[] seen=new boolean[w*h]; int[] st=new int[w*h]; int best=0; float[] out=null;
        for(int y=h*9/100;y<h*75/100;y++) for(int x=0;x<w;x++){
            int i=y*w+x; if(seen[i]||!green(p[i])) continue;
            int n=0,area=0,x0=x,x1=x,y0=y,y1=y; st[n++]=i; seen[i]=true;
            while(n>0){int k=st[--n],kx=k%w,ky=k/w; area++;
                x0=Math.min(x0,kx);x1=Math.max(x1,kx);y0=Math.min(y0,ky);y1=Math.max(y1,ky);
                int[] nb={kx>0?k-1:-1,kx<w-1?k+1:-1,k-w,k+w};
                for(int m:nb) if(m>=0&&m<w*h&&!seen[m]&&green(p[m])){seen[m]=true;st[n++]=m;}}
            int bw=x1-x0+1,bh=y1-y0+1;
            boolean minimap=x0<w*.2f&&y0<h*.33f;
            if(!minimap&&bh>=4&&bh<=w/80&&bw>=10&&bw<=w/10&&bw>=bh*2&&area>bw*bh*.7f&&area>best){
                best=area; out=new float[]{x0+w*.035f,y0+h*.11f};}
        }
        return out;
    }
}
