package no.apagg.potatrack;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.location.*;
import android.os.*;
import java.io.File;
import java.util.*;

public final class TrackingService extends Service implements LocationListener {
    public static final String STOP="no.apagg.potatrack.STOP";
    private static final String CHECK="no.apagg.potatrack.CHECK_TIMEOUT";
    public static volatile boolean active;
    public static volatile String status="Klar",currentName="";
    public static volatile Double speed;
    public static volatile int points;
    interface StopListener {void stopped(String reason);}
    private static final List<StopListener> listeners=new ArrayList<>();
    static void addStopListener(StopListener l){listeners.add(l);}
    static void removeStopListener(StopListener l){listeners.remove(l);}
    private static TrackingService instance;
    private RecordingPolicy policy;
    private GpsAutoStopPolicy watchdog;
    private boolean autoStop;
    private LocationManager locations;
    private File file;
    private AlarmManager alarms;
    private PendingIntent wakeup;
    private long scheduledDeadline,lastCallback;
    private int measurements;
    private String stopCause="tjeneste avsluttet";
    private void logState(String event){
        if(watchdog==null)return;
        long now=SystemClock.elapsedRealtime();
        int pending=policy.pendingCount();
        String remaining=autoStop?Long.toString(Math.max(0,watchdog.deadline()-now)/1000):"av";
        GpsLog.event(this,event+" | lagret="+points+" ventende="+pending+
            " forkastet="+(measurements-points-pending)+" signal_s="+watchdog.signalAge(now)/1000+
            " bevegelse_s="+watchdog.movementAge(now)/1000+" til_stopp_s="+remaining+
            " etter_kjøring="+policy.waitingAfterDriving()+" alle_farter="+TrackSettings.allSpeeds(this));
    }
    private final Runnable recovery=new Runnable(){public void run(){if(!active)return;if(!checkTimeout()&&SystemClock.elapsedRealtime()-lastCallback>=45000)retryLocation();if(active)handler.postDelayed(this,15000);}};
    static void stopFromMap(Context context){
        if(instance!=null)instance.stopCause="GPS av fra kart";
        context.stopService(new Intent(context,TrackingService.class));
    }
    static void retryLocation(){if(instance!=null&&active)instance.reconnect();}
    private void reconnect(){
        if(!active)return;
        logState("Ny GPS-tilkobling");
        lastCallback=SystemClock.elapsedRealtime();
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
            stopCause="posisjonstillatelse mangler";
            status="Nøyaktig posisjon mangler";
            stopSelf();
            return;
        }
        if(!locations.isProviderEnabled(LocationManager.GPS_PROVIDER)){
            logState("GPS fortsatt deaktivert");
            return;
        }
        try{
            locations.removeUpdates(this);
            policy.pause("Venter på GPS – kobler til på nytt");
            status=policy.status;
            speed=null;
            locations.requestLocationUpdates(LocationManager.GPS_PROVIDER,3000,0,this);
        }catch(SecurityException e){
            stopCause="posisjonstillatelse mangler";
            status="Nøyaktig posisjon mangler";
            stopSelf();
            return;
        }catch(IllegalArgumentException e){
            status="GPS utilgjengelig – prøver igjen";
            logState(status);
        }
        getSystemService(NotificationManager.class).notify(1,notification());
    }
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable timeout=()->{cancelTimeout();checkTimeout();};
    private final AlarmManager.OnAlarmListener wakeListener=()->timeout.run();
    private final SharedPreferences.OnSharedPreferenceChangeListener settingsListener=(p,key)->settingsChanged();
    @Override public void onCreate(){
        super.onCreate();instance=this;policy=new RecordingPolicy(getSharedPreferences("state",0).getBoolean("afterDriving",false),TrackSettings.allSpeeds(this));
        autoStop=TrackSettings.autoStop(this);locations=(LocationManager)getSystemService(LOCATION_SERVICE);alarms=getSystemService(AlarmManager.class);
        wakeup=PendingIntent.getBroadcast(this,42,new Intent(this,TimeoutReceiver.class).setAction(CHECK),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        TrackSettings.prefs(this).registerOnSharedPreferenceChangeListener(settingsListener);
        NotificationChannel ch=new NotificationChannel("tracking","GPS-opptak",NotificationManager.IMPORTANCE_LOW);getSystemService(NotificationManager.class).createNotificationChannel(ch);
    }
    private Notification notification(){
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,TrackingService.class).setAction(STOP),PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this,"tracking").setSmallIcon(android.R.drawable.ic_menu_mylocation).setContentTitle("POTA Spor – GPS på").setContentText(status).setContentIntent(open).setOngoing(true).addAction(new Notification.Action.Builder(android.R.drawable.ic_media_pause,"Slå av GPS",stop).build()).build();
    }
    @Override public int onStartCommand(Intent intent,int flags,int id){
        if(intent==null||STOP.equals(intent.getAction())){stopCause=intent==null?"tomt oppstartsoppdrag":"stopp fra varsel";stopSelf();return START_NOT_STICKY;}
        if(active)return START_NOT_STICKY;
        GpsLog.event(this,"Forespørsel om GPS-start");
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){status="Nøyaktig posisjon mangler";GpsLog.event(this,status);stopSelf();return START_NOT_STICKY;}
        try{
            status="Venter på GPS";speed=null;points=0;startForeground(1,notification());
            file=TrackStore.create(this);currentName=file.getName();active=true;watchdog=new GpsAutoStopPolicy(SystemClock.elapsedRealtime());persistDriving();
            logState("Start fra kart eller Gjenoppta GPS-sporing, versjon "+BuildConfig.VERSION_NAME);
            getSharedPreferences("state",0).edit().putBoolean("interrupted",true).remove("lastStop").putString("file",currentName).putLong("started",System.currentTimeMillis()).putInt("battery",battery(this)).apply();
            locations.requestLocationUpdates(LocationManager.GPS_PROVIDER,3000,0,this);lastCallback=SystemClock.elapsedRealtime();handler.postDelayed(recovery,15000);armTimeout();
        }catch(Exception e){GpsLog.event(this,"Oppstartsfeil "+e.getClass().getSimpleName());status="Kunne ikke starte opptak: "+e.getMessage();stopSelf();}
        return START_NOT_STICKY;
    }
    private void persistDriving(){if(getSharedPreferences("state",0).getBoolean("afterDriving",false)!=policy.waitingAfterDriving())getSharedPreferences("state",0).edit().putBoolean("afterDriving",policy.waitingAfterDriving()).apply();}
    private void settingsChanged(){
        boolean before=autoStop;autoStop=TrackSettings.autoStop(this);policy.setRecordAllSpeeds(TrackSettings.allSpeeds(this));persistDriving();
        if(autoStop&&!before)watchdog=new GpsAutoStopPolicy(SystemClock.elapsedRealtime());
        logState("Innstillinger oppdatert");
        cancelTimeout();if(active)checkTimeout();
    }
    private void cancelTimeout(){handler.removeCallbacks(timeout);if(alarms!=null){alarms.cancel(wakeListener);if(wakeup!=null)alarms.cancel(wakeup);}scheduledDeadline=0;}
    private void armTimeout(){
        if(!active||!autoStop||watchdog==null)return;
        long deadline=watchdog.deadline();if(scheduledDeadline>0&&scheduledDeadline<=deadline)return;
        scheduledDeadline=deadline;
        handler.postDelayed(timeout,Math.max(1,deadline-SystemClock.elapsedRealtime()));
        // Listener alarms need no exact-alarm permission. The idle-allowed alarm is a fallback
        // in deep idle, where Android may defer execution. No permanent wake lock is held.
        try{alarms.setExact(AlarmManager.ELAPSED_REALTIME_WAKEUP,deadline,"POTA GPS-stopp",wakeListener,handler);}catch(SecurityException ignored){/* Idle fallback still runs. */}
        alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,deadline,wakeup);
    }
    private boolean checkTimeout(){
        if(!active)return false;
        GpsAutoStopPolicy.Reason reason=autoStop&&watchdog!=null?watchdog.reason(SystemClock.elapsedRealtime()):null;
        if(reason!=null){stopCause=reason.name();status=reason==GpsAutoStopPolicy.Reason.NO_SIGNAL?"GPS stoppet automatisk – 30 minutter uten brukbart signal":"GPS stoppet automatisk – 30 minutter uten bevegelse";stopSelf();return true;}
        armTimeout();return false;
    }
    @Override public void onLocationChanged(Location l){
        if(!active||file==null||checkTimeout())return;
        lastCallback=SystemClock.elapsedRealtime();
        try{
            long now=SystemClock.elapsedRealtime();Double v=l.hasSpeed()?(double)l.getSpeed():null;
            TrackEngine.Fix fix=new TrackEngine.Fix(l.getLatitude(),l.getLongitude(),l.getTime(),l.getElapsedRealtimeNanos()/1_000_000,l.hasAccuracy()?l.getAccuracy():Double.POSITIVE_INFINITY,v);
            watchdog.observe(fix,now);
            measurements++;
            int previousPending=policy.pendingCount();
            List<TrackEngine.Point> accepted=policy.add(fix,now);
            if(!accepted.isEmpty()){TrackStore.appendAll(file,accepted);points+=accepted.size();}
            String result=accepted.isEmpty()?policy.measurementReason():"lagret nå="+accepted.size();
            if(accepted.isEmpty() && policy.pendingCount()>previousPending)result="bufret";
            logState(policy.status+" | "+result+" nøyaktighet_m="+fix.accuracy()+" fart_m_s="+v);
            persistDriving();status=policy.status;speed=policy.speedKmh;getSystemService(NotificationManager.class).notify(1,notification());
        }catch(Exception e){stopCause="feil "+e.getClass().getSimpleName();status="Opptak stoppet – lagring feilet";stopSelf();}
    }
    @Override public void onProviderDisabled(String provider){if(!active)return;policy.pause("GPS er slått av – venter");status=policy.status;logState(status);speed=null;getSystemService(NotificationManager.class).notify(1,notification());}
    @Override public void onProviderEnabled(String provider){if(!active)return;reconnect();}
    @Override public void onStatusChanged(String provider,int state,Bundle extras){}
    @Override public void onDestroy(){
        if(active){
            policy.pause(status);
            logState("Stopp: "+stopCause+" | "+status);
        }
        handler.removeCallbacks(recovery);cancelTimeout();TrackSettings.prefs(this).unregisterOnSharedPreferenceChangeListener(settingsListener);
        if(locations!=null)locations.removeUpdates(this);active=false;if(instance==this)instance=null;
        if(status.startsWith("Registrerer")||status.startsWith("Pause")||status.startsWith("Venter"))status="Opptak stoppet – sporet er lagret";
        getSharedPreferences("state",0).edit().putBoolean("interrupted",false).putString("lastStop",status).apply();
        speed=null;for(StopListener l:new ArrayList<>(listeners))l.stopped(status);
        stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();
    }
    /** An explicit private receiver wakes the already running service; it never starts GPS. */
    public static final class TimeoutReceiver extends BroadcastReceiver {
        @Override public void onReceive(Context c,Intent i){if(CHECK.equals(i.getAction())&&instance!=null)instance.timeout.run();}
    }
    public static int battery(Context c){Intent i=c.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));return i==null?-1:Math.round(i.getIntExtra(BatteryManager.EXTRA_LEVEL,0)*100f/Math.max(1,i.getIntExtra(BatteryManager.EXTRA_SCALE,100)));}
    @Override public IBinder onBind(Intent i){return null;}
}
