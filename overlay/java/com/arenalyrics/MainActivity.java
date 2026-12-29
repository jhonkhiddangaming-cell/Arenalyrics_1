package com.arenalyrics;
import android.app.Activity; import android.content.Intent; import android.media.projection.MediaProjectionManager;
import android.net.Uri; import android.os.*; import android.provider.Settings; import android.widget.*;
public class MainActivity extends Activity {
    LinearLayout box;
    protected void onCreate(Bundle b){
        super.onCreate(b); box=new LinearLayout(this); box.setOrientation(1); box.setPadding(48,96,48,48);
        add("1. Allow overlay",()->startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()))));
        add("2. Start (play a song first)",()->{
            if(!Settings.canDrawOverlays(this)){Toast.makeText(this,"Do step 1 first",0).show();return;}
            startActivityForResult(getSystemService(MediaProjectionManager.class).createScreenCaptureIntent(),3);});
        add("Stop",()->stopService(new Intent(this,OverlayService.class)));
        setContentView(box);
        if(Build.VERSION.SDK_INT>=33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},0);
    }
    void add(String t,Runnable r){Button x=new Button(this);x.setText(t);x.setOnClickListener(v->r.run());box.addView(x);}
    protected void onActivityResult(int q,int res,Intent d){
        if(q==3&&res==RESULT_OK&&d!=null) startForegroundService(new Intent(this,OverlayService.class).putExtra("code",res).putExtra("data",d));
    }
}
