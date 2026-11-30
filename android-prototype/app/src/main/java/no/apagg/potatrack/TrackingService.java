package no.apagg.potatrack;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.location.*;
import android.os.*;
import java.io.File;

public final class TrackingService extends Service implements LocationListener {
    public static final String STOP="no.apagg.potatrack.STOP";
    public static volatile boolean active;
    public static volatile String status="Klar", currentName="";
    public static volatile Double speed;
    public static volatile int points;
    private RecordingPolicy policy;
    private LocationManager locations;
    private File file;
    @Override public void onCreate(){super.onCreate();policy=new RecordingPolicy(getSharedPreferences("state",0).getBoolean("afterDriving",false));locations=(LocationManager)getSystemService(LOCATION_SERVICE);NotificationChannel ch=new NotificationChannel("tracking","GPS-opptak",NotificationManager.IMPORTANCE_LOW);getSystemService(NotificationManager.class).createNotificationChannel(ch);}
    private Notification notification(){
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,TrackingService.class).setAction(STOP),PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this,"tracking").setSmallIcon(android.R.drawable.ic_menu_mylocation).setContentTitle("POTA Spor – opptak på").setContentText(status).setContentIntent(open).setOngoing(true).addAction(new Notification.Action.Builder(android.R.drawable.ic_media_pause,"Slå av GPS",stop).build()).build();
    }
    @Override public int onStartCommand(Intent intent,int flags,int id){
        if(intent==null||STOP.equals(intent.getAction())){stopSelf();return START_NOT_STICKY;}
        if(active)return START_NOT_STICKY;
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){status="Nøyaktig posisjon mangler";stopSelf();return START_NOT_STICKY;}
        try{
            status="Venter på GPS";speed=null;points=0;
            startForeground(1,notification());
            file=TrackStore.create(this);currentName=file.getName();active=true;
            getSharedPreferences("state",0).edit().putBoolean("interrupted",true).putString("file",currentName).putLong("started",System.currentTimeMillis()).putInt("battery",battery(this)).apply();
            locations.requestLocationUpdates(LocationManager.GPS_PROVIDER,3000,0,this);
        }catch(Exception e){status="Kunne ikke starte opptak: "+e.getMessage();stopSelf();}
        return START_NOT_STICKY;
    }
    @Override public void onLocationChanged(Location l){
        if(!active||file==null)return;
        try{
            Double v=l.hasSpeed()?(double)l.getSpeed():null;
            java.util.List<TrackEngine.Point> accepted=policy.add(new TrackEngine.Fix(l.getLatitude(),l.getLongitude(),l.getTime(),l.getElapsedRealtimeNanos()/1_000_000,l.hasAccuracy()?l.getAccuracy():Double.POSITIVE_INFINITY,v),SystemClock.elapsedRealtime());
            if(!accepted.isEmpty()){TrackStore.appendAll(file,accepted);points+=accepted.size();}
            if(getSharedPreferences("state",0).getBoolean("afterDriving",false)!=policy.waitingAfterDriving())getSharedPreferences("state",0).edit().putBoolean("afterDriving",policy.waitingAfterDriving()).apply();
            status=policy.status;speed=policy.speedKmh;getSystemService(NotificationManager.class).notify(1,notification());
        }catch(Exception e){status="Opptak stoppet – lagring feilet";stopSelf();}
    }
    @Override public void onProviderDisabled(String provider){policy.pause("GPS er slått av – venter");status=policy.status;speed=null;getSystemService(NotificationManager.class).notify(1,notification());}
    @Override public void onProviderEnabled(String provider){policy.pause("Venter på GPS");status=policy.status;}
    @Override public void onStatusChanged(String provider,int state,Bundle extras){}
    @Override public void onDestroy(){
        if(locations!=null)locations.removeUpdates(this);active=false;
        getSharedPreferences("state",0).edit().putBoolean("interrupted",false).apply();
        if(status.startsWith("Registrerer")||status.startsWith("Pause")||status.startsWith("Venter"))status="Opptak stoppet – sporet er lagret";
        stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();
    }
    public static int battery(Context c){Intent i=c.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));return i==null?-1:Math.round(i.getIntExtra(BatteryManager.EXTRA_LEVEL,0)*100f/Math.max(1,i.getIntExtra(BatteryManager.EXTRA_SCALE,100)));}
    @Override public IBinder onBind(Intent i){return null;}
}
