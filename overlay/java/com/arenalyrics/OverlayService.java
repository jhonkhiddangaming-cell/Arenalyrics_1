package com.arenalyrics;
import android.app.*; import android.content.*; import android.content.res.Configuration;
import android.graphics.*; import android.hardware.display.*; import android.media.*;
import android.media.projection.*; import android.net.Uri; import java.net.*; import android.database.Cursor; import android.os.*;
import android.util.DisplayMetrics; import android.view.*;
import java.io.*; import java.util.*; import java.util.regex.*;

public class OverlayService extends Service {
    static final class Word{String t;float[] r;long born;}
    final Handler ui=new Handler(Looper.getMainLooper());
    final List<Word> trail=new ArrayList<>(); final TreeMap<Integer,String> lrc=new TreeMap<>();
    WindowManager wm; View view; androidx.media3.session.MediaController player; MediaProjection proj; VirtualDisplay vd;
    ImageReader reader; HandlerThread thread; Handler bg;
    volatile float[] hero; long seen,lastScan; int line=-1,shown,cw,ch;

    public IBinder onBind(Intent i){return null;}
    com.google.common.util.concurrent.ListenableFuture<androidx.media3.session.MediaController> future; String current="";
    Notification.Action button(String label,String a,int q){
        PendingIntent i=PendingIntent.getService(this,q,new Intent(this,OverlayService.class).setAction(a),PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Action.Builder((android.graphics.drawable.Icon)null,label,i).build();
    }
    public int onStartCommand(Intent in,int f,int id){
        String a=in==null?"stop":in.getAction();
        if("stop".equals(a)){stopSelf();return START_NOT_STICKY;}
        if(proj!=null){
            if("next".equals(a)&&player!=null) player.seekToNext();
            if("hide".equals(a)&&view!=null) view.setVisibility(view.getVisibility()==View.VISIBLE?View.INVISIBLE:View.VISIBLE);
            return START_NOT_STICKY;
        }
        if(a!=null){stopSelf();return START_NOT_STICKY;}
        getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("al","ArenaLyrics",NotificationManager.IMPORTANCE_LOW));
        Notification n=new Notification.Builder(this,"al").setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("ArenaLyrics running")
            .addAction(button("Next","next",1)).addAction(button("Hide / show","hide",2)).addAction(button("Stop","stop",3)).build();
        if(Build.VERSION.SDK_INT>=29) startForeground(7001,n,32); else startForeground(7001,n);
        try{
            proj=getSystemService(MediaProjectionManager.class).getMediaProjection(in.getIntExtra("code",0),in.getParcelableExtra("data"));
            thread=new HandlerThread("cv");thread.start();bg=new Handler(thread.getLooper());
            proj.registerCallback(new MediaProjection.Callback(){public void onStop(){stopSelf();}},ui);
            capture(); overlay(); connect();
        }catch(Exception e){toast("Start failed: "+e.getMessage());stopSelf();}
        return START_NOT_STICKY;
    }
    void toast(String t){android.widget.Toast.makeText(this,t,1).show();}
    void connect(){
        for(androidx.media3.session.SessionToken t:androidx.media3.session.SessionToken.getAllServiceTokens(this)){
            if(!t.getPackageName().equals(getPackageName())) continue;
            future=new androidx.media3.session.MediaController.Builder(this,t).buildAsync();
            future.addListener(()->{try{player=future.get();}catch(Exception e){toast("Can't reach the player");}},getMainExecutor());
            return;
        }
        toast("Player not found");
    }
    void watch(){
        androidx.media3.common.MediaMetadata m=player.getMediaMetadata(); long ms=player.getDuration();
        String key=m.title+"|"+m.artist;
        if(m.title==null||ms<=0||key.equals(current)) return;
        current=key; lrc.clear(); trail.clear(); line=-1;
        String title=m.title.toString().replaceAll("\\s*[\\(\\[].*?[\\)\\]]",""),artist=m.artist==null?"":m.artist.toString().split("[,&]")[0];
        new Thread(()->{try{
            URLConnection c=new URL("https://lrclib.net/api/search?track_name="+URLEncoder.encode(title,"UTF-8")+"&artist_name="+URLEncoder.encode(artist.trim(),"UTF-8")).openConnection();
            c.setRequestProperty("User-Agent","ArenaLyrics/0.3"); c.setConnectTimeout(10000); c.setReadTimeout(10000);
            org.json.JSONArray all=new org.json.JSONArray(new Scanner(c.getInputStream(),"UTF-8").useDelimiter("\\A").next());
            String best=null; double gap=8;
            for(int i=0;i<all.length();i++){org.json.JSONObject o=all.getJSONObject(i);
                double g=Math.abs(o.optDouble("duration")-ms/1000.0);
                if(!o.isNull("syncedLyrics")&&g<gap){gap=g;best=o.getString("syncedLyrics");}}
            String found=best;
            ui.post(()->{if(!key.equals(current)) return; if(found==null) toast("No synced lyrics for "+title); else parse(found);});
        }catch(Exception e){ui.post(()->toast("Lyrics lookup failed"));}}).start();
    }
    void parse(String text){
        Pattern p=Pattern.compile("\\[(\\d+):(\\d+(?:\\.\\d+)?)\\](.*)");
        for(String s:text.split("\n")){Matcher m=p.matcher(s);
            if(m.find()) lrc.put((int)((Integer.parseInt(m.group(1))*60+Float.parseFloat(m.group(2)))*1000),m.group(3).trim());}
    }
    void capture(){
        DisplayMetrics d=new DisplayMetrics();
        getSystemService(DisplayManager.class).getDisplay(0).getRealMetrics(d);
        cw=960;ch=960*d.heightPixels/d.widthPixels;
        ImageReader old=reader;
        reader=ImageReader.newInstance(cw,ch,PixelFormat.RGBA_8888,2);
        reader.setOnImageAvailableListener(this::scan,bg);
        if(vd==null) vd=proj.createVirtualDisplay("a",cw,ch,d.densityDpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader.getSurface(),null,null);
        else{vd.resize(cw,ch,d.densityDpi);vd.setSurface(reader.getSurface());old.close();}
    }
    void scan(ImageReader r){
        try(Image im=r.acquireLatestImage()){
            long now=SystemClock.uptimeMillis(); if(im==null||now-lastScan<110) return; lastScan=now;
            int w=im.getWidth(),h=im.getHeight(),stride=im.getPlanes()[0].getRowStride();
            java.nio.ByteBuffer b=im.getPlanes()[0].getBuffer(); int[] px=new int[w*h];
            for(int y=0;y<h;y++) for(int x=0;x<w;x++){int i=y*stride+x*4;
                px[y*w+x]=(b.get(i)&255)<<16|(b.get(i+1)&255)<<8|(b.get(i+2)&255);}
            float[] f=HeroDetector.find(px,w,h);
            if(f!=null){hero=new float[]{f[0]/w,f[1]/h};seen=now;} else if(now-seen>1200) hero=null;
        }catch(IllegalStateException ignored){}
    }
    void spawn(Paint p,float w,float h){
        if(player==null) return; watch(); int pos=(int)player.getCurrentPosition();
        Map.Entry<Integer,String> e=lrc.floorEntry(pos); if(e==null) return;
        if(e.getKey()!=line){line=e.getKey();shown=0;}
        String[] words=e.getValue().split("\\s+");
        Integer after=lrc.higherKey(line); int dur=Math.min(after==null?3000:after-line,4000);
        int due=Math.min(words.length,1+(pos-line)*words.length/Math.max(dur,1));
        for(;shown<due;shown++){
            Word d=new Word();d.t=words[shown].toUpperCase();d.born=SystemClock.uptimeMillis();
            if(d.t.isEmpty()) continue;
            p.setTextSize(h*.05f);
            List<float[]> taken=new ArrayList<>(); for(Word o:trail) taken.add(o.r);
            float tw=p.measureText(d.t)+12;
            while((d.r=Placer.place(tw,h*.06f,hero,shown,taken,w,h))==null&&!trail.isEmpty()){trail.remove(0);taken.remove(0);}
            if(d.r!=null) trail.add(d);
            if(trail.size()>8) trail.remove(0);
        }
    }
    void overlay(){
        wm=getSystemService(WindowManager.class);
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.DEFAULT_BOLD);
        view=new View(this){protected void onDraw(Canvas c){
            float w=getWidth(),h=getHeight(); spawn(p,w,h); long now=SystemClock.uptimeMillis();
            trail.removeIf(o->now-o.born>3000);
            float[] at=hero,box=at==null?null:Placer.hero(at[0],at[1],w,h);
            for(Word o:trail){
                if(box!=null&&Placer.hit(box,o.r)) o.born=Math.min(o.born,now-2750); // hero walked into it
                float age=(now-o.born)/3000f;
                p.setTextSize(h*.05f*Math.min(1,.6f+age*4));
                p.setColor(0xFFE040FB);p.setShadowLayer(14,0,0,0xFF7B1FA2);
                p.setAlpha((int)(255*Math.max(0,Math.min(1,(1-age)*2))));
                c.drawText(o.t,(o.r[0]+o.r[2])/2,(o.r[1]+o.r[3])/2+h*.017f,p);}
            postInvalidateOnAnimation();
        }};
        WindowManager.LayoutParams l=new WindowManager.LayoutParams(-1,-1,2038,
            8|16|256|512,PixelFormat.TRANSLUCENT); // not focusable, not touchable, full screen
        l.alpha=Build.VERSION.SDK_INT>=31?getSystemService(android.hardware.input.InputManager.class).getMaximumObscuringOpacityForTouch():.8f;
        if(Build.VERSION.SDK_INT>=30) l.layoutInDisplayCutoutMode=3;
        wm.addView(view,l);
    }
    public void onConfigurationChanged(Configuration c){if(vd!=null) capture();}
    public void onDestroy(){
        if(view!=null) wm.removeView(view); if(player!=null) player.release();
        if(vd!=null) vd.release(); if(proj!=null) proj.stop();
        if(reader!=null) reader.close(); if(thread!=null) thread.quitSafely();
    }
}
