package com.arenalyrics;
import android.app.Activity; import android.content.Intent; import android.media.projection.MediaProjectionManager;
import android.net.Uri; import android.os.*; import android.provider.Settings; import android.widget.*;
public class MainActivity extends Activity {
    Uri song,lrc; LinearLayout box;
    protected void onCreate(Bundle b){
        super.onCreate(b); box=new LinearLayout(this); box.setOrientation(1); box.setPadding(48,96,48,48);
        add("1. Pick song",()->pick(1,"audio/*"));
        add("2. Pick .lrc lyrics",()->pick(2,"*/*"));
        add("3. Allow overlay",()->startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()))));
        add("4. Start",()->{
            if(song==null||lrc==null||!Settings.canDrawOverlays(this)){Toast.makeText(this,"Finish steps 1-3 first",0).show();return;}
            startActivityForResult(getSystemService(MediaProjectionManager.class).createScreenCaptureIntent(),3);});
        add("Stop",()->stopService(new Intent(this,OverlayService.class)));
        setContentView(box);
        if(Build.VERSION.SDK_INT>=33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},0);
    }
    void add(String t,Runnable r){Button x=new Button(this);x.setText(t);x.setOnClickListener(v->r.run());box.addView(x);}
    void pick(int code,String type){startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(type),code);}
    protected void onActivityResult(int q,int res,Intent d){
        if(res!=RESULT_OK||d==null) return;
        if(q==1) song=d.getData(); else if(q==2) lrc=d.getData();
        else startForegroundService(new Intent(this,OverlayService.class).putExtra("code",res).putExtra("data",d)
            .putExtra("song",song).putExtra("lrc",lrc).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
    }
}
