p='app/src/main/AndroidManifest.xml'; s=open(p).read()
add=''.join(f'<uses-permission android:name="android.permission.{x}"/>\n' for x in
 ['INTERNET','SYSTEM_ALERT_WINDOW','FOREGROUND_SERVICE','FOREGROUND_SERVICE_MEDIA_PROJECTION','POST_NOTIFICATIONS'] if f'permission.{x}"' not in s)
s=s.replace('<application',add+'<application',1)
s=s.replace('</application>','''<activity android:name="com.arenalyrics.MainActivity" android:label="ArenaLyrics" android:exported="true" android:taskAffinity="com.arenalyrics">
<intent-filter><action android:name="android.intent.action.MAIN"/><category android:name="android.intent.category.LAUNCHER"/></intent-filter></activity>
<service android:name="com.arenalyrics.OverlayService" android:foregroundServiceType="mediaProjection"/>
</application>''')
open(p,'w').write(s)
