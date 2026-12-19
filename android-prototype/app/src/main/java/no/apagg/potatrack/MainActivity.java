package no.apagg.potatrack;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.util.*;

/** The map is the only screen. Recording follows its GPS switch, not map following. */
public final class MainActivity extends Activity {
    MapPanel mapPanel;
    ParkDataStore dataStore;
    private boolean resumed,hadDataNetwork;
    private long dataCheckAt;
    private FrameLayout host;
    private File exporting;
    String gpsToken="",optionsToken="";
    private int gpsRequest;
    private final TrackingService.StopListener gpsStopped=reason->{gpsRequest++;gpsWanted=false;starting=false;sawService=false;if(mapPanel!=null)mapPanel.stopGps(reason);};
    private boolean gpsWanted,permissionPending,starting,sawService;
    private void applyRotation(){setRequestedOrientation(TrackSettings.rotation(this)?android.content.pm.ActivityInfo.SCREEN_ORIENTATION_USER:android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);}
    @Override public void onConfigurationChanged(android.content.res.Configuration config){super.onConfigurationChanged(config);if(mapPanel!=null)mapPanel.post(()->mapPanel.evaluateJavascript("window.potaAndroidResize && window.potaAndroidResize()",null));}
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable tick=new Runnable(){public void run(){
        if(TrackingService.active){sawService=true;starting=false;}
        else if(sawService){gpsWanted=false;sawService=false;}
        if(mapPanel!=null)mapPanel.render(false);
        if(android.os.SystemClock.elapsedRealtime()>=dataCheckAt){dataCheckAt=android.os.SystemClock.elapsedRealtime()+60000;checkParkData();}
        handler.postDelayed(this,1000);
    }};
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        applyRotation();
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        getWindow().setStatusBarColor(Color.rgb(247,249,252));getWindow().setNavigationBarColor(Color.rgb(247,249,252));
        if(!TrackingService.active&&getSharedPreferences("state",0).getBoolean("interrupted",false)){
            GpsLog.event(this,"Forrige opptak avbrutt uten registrert stopp");
            TrackingService.status="Forrige opptak ble avbrutt. Lagrede punkter er bevart.";
            getSharedPreferences("state",0).edit().putBoolean("interrupted",false).apply();
        }
        if(!TrackingService.active&&"Klar".equals(TrackingService.status))TrackingService.status=getSharedPreferences("state",0).getString("lastStop","Klar");
        gpsWanted=TrackingService.active;sawService=TrackingService.active;
        if(b!=null){String n=b.getString("exporting");if(validName(n))exporting=new File(TrackStore.directory(this),n);}
        host=new FrameLayout(this);host.setBackgroundColor(Color.rgb(247,249,252));
        host.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
        try{dataStore=ParkDataStore.get(this);}catch(IOException e){message("Parkdata fra appen brukes – kunne ikke åpne oppdateringslager");}
        mapPanel=new MapPanel(this);host.addView(mapPanel,new FrameLayout.LayoutParams(-1,-1));setContentView(host);TrackingService.addStopListener(gpsStopped);
    }
    private void checkParkData(){
        if(!resumed||dataStore==null)return;
        android.net.ConnectivityManager manager=(android.net.ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);
        android.net.NetworkCapabilities caps=manager.getNetworkCapabilities(manager.getActiveNetwork());
        if(caps==null||!caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)||!caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED)){hadDataNetwork=false;return;}
        if(!hadDataNetwork){dataStore.networkAvailable();hadDataNetwork=true;}
        dataStore.checkAsync(()->runOnUiThread(()->{if(!isDestroyed()){mapPanel.invalidateTracks();mapPanel.render(false);}}));
    }
    boolean gpsEnabled(){return gpsWanted;}
    Set<String> selectedTracks(){return new HashSet<>(getSharedPreferences("tracks",0).getStringSet("visible",Collections.emptySet()));}
    static boolean validName(String n){return n!=null&&n.matches("spor-[0-9]+\\.csv");}
    private File track(String name){if(!validName(name))return null;File f=new File(TrackStore.directory(this),name);return f.isFile()?f:null;}
    void command(JSONObject data) throws JSONException {
        switch(data.optString("command")){
            case "ready":mapPanel.invalidateTracks();mapPanel.render(false);break;
            case "gps":if(data.opt("enabled") instanceof Boolean){gpsToken=data.optString("token");setGps(data.getBoolean("enabled"));}break;
            case "setting":{
                String key=data.optString("key");if(!TrackSettings.ALL_SPEEDS.equals(key)&&!TrackSettings.AUTO_STOP.equals(key)&&!TrackSettings.ROTATION.equals(key))return;
                if(!(data.opt("enabled") instanceof Boolean))return;
                optionsToken=data.optString("token");TrackSettings.prefs(this).edit().putBoolean(key,data.getBoolean("enabled")).apply();if(TrackSettings.ROTATION.equals(key))applyRotation();mapPanel.render(false);break;
            }
            case "retryGps":if(gpsWanted&&TrackingService.active)TrackingService.retryLocation();else setGps(true);break;
            case "select":{
                File f=track(data.optString("id"));if(f==null||!(data.opt("selected") instanceof Boolean))return;
                Set<String> ids=selectedTracks();if(data.getBoolean("selected"))ids.add(f.getName());else ids.remove(f.getName());
                getSharedPreferences("tracks",0).edit().putStringSet("visible",ids).apply();mapPanel.render(false);break;
            }
            case "exportDiagnostics":{
                Intent picker=new Intent(Intent.ACTION_CREATE_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain")
                    .putExtra(Intent.EXTRA_TITLE,"pota-gps-"+System.currentTimeMillis()+".txt");
                try{startActivityForResult(picker,3);}
                catch(ActivityNotFoundException e){message("Kunne ikke åpne filvelgeren");}
                break;
            }
            case "export":{
                File f=track(data.optString("id"));if(f==null)return;exporting=f;
                Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/gpx+xml").putExtra(Intent.EXTRA_TITLE,f.getName().replace(".csv",".gpx"));startActivityForResult(i,2);break;
            }
            case "delete":{
                File f=track(data.optString("id"));if(f==null)return;
                if(TrackingService.active&&f.getName().equals(TrackingService.currentName)){message("Pågående spor kan ikke slettes mens GPS er på");return;}
                new AlertDialog.Builder(this).setTitle("Slette sporet?").setMessage("Dette fjerner sporet fra denne telefonen.").setNegativeButton("Avbryt",null).setPositiveButton("Slett",(d,w)->{
                    if(!f.delete())message("Kunne ikke slette sporet");else{Set<String> ids=selectedTracks();ids.remove(f.getName());getSharedPreferences("tracks",0).edit().putStringSet("visible",ids).apply();mapPanel.render(false);}
                }).show();break;
            }
            default:break;
        }
    }
    void setGps(boolean enabled){
        gpsWanted=enabled;
        if(!enabled){gpsRequest++;starting=false;TrackingService.stopFromMap(this);mapPanel.render(false);return;}
        if(TrackingService.active||starting||permissionPending)return;
        ArrayList<String> need=new ArrayList<>();
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){need.add(Manifest.permission.ACCESS_COARSE_LOCATION);need.add(Manifest.permission.ACCESS_FINE_LOCATION);}
        if(Build.VERSION.SDK_INT>=33&&!getPreferences(0).getBoolean("askedNotifications",false)&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){
            getPreferences(0).edit().putBoolean("askedNotifications",true).apply();need.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        if(!need.isEmpty()){permissionPending=true;requestPermissions(need.toArray(new String[0]),1);return;}
        try{
            final int request=++gpsRequest;starting=true;startForegroundService(new Intent(this,TrackingService.class));
            handler.postDelayed(()->{if(request!=gpsRequest||!gpsWanted)return;starting=false;if(!TrackingService.active){gpsWanted=false;message(TrackingService.status);}else sawService=true;mapPanel.invalidateTracks();mapPanel.render(false);},5000);
        }catch(Exception e){starting=false;gpsWanted=false;GpsLog.event(this,"Tjenestestart feilet "+e.getClass().getSimpleName());message("Kunne ikke starte GPS-opptak: "+e.getMessage());mapPanel.render(false);}
    }
    void requestMapLocationPermission(){
        if(permissionPending)return;
        permissionPending=true;requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.ACCESS_FINE_LOCATION},2);
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] grants){
        super.onRequestPermissionsResult(code,permissions,grants);if(code!=1&&code!=2)return;permissionPending=false;
        mapPanel.replyLocationPermission();
        if(!gpsWanted)return;
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED){setGps(true);}
        else{gpsWanted=false;GpsLog.event(this,"GPS avvist: mangler nøyaktig posisjon");message("Tillat nøyaktig posisjon for å lagre spor når GPS er på.");mapPanel.render(false);}
    }
    void message(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==3 && result==RESULT_OK && data!=null && data.getData()!=null){
            GpsLog.export(this,data.getData());
        }
        if(request==2&&result==RESULT_OK&&data!=null&&data.getData()!=null&&exporting!=null){try(OutputStream out=getContentResolver().openOutputStream(data.getData())){if(out==null)throw new IOException();TrackStore.gpx(exporting,out);message("GPX lagret");}catch(IOException e){message("Kunne ikke eksportere GPX");}}
        exporting=null;
    }
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);if(exporting!=null)b.putString("exporting",exporting.getName());}
    @Override protected void onResume(){super.onResume();resumed=true;dataCheckAt=0;if(mapPanel!=null){mapPanel.onResume();mapPanel.useLatestParkData();mapPanel.invalidateTracks();}handler.removeCallbacks(tick);handler.post(tick);}
    @Override protected void onPause(){resumed=false;handler.removeCallbacks(tick);if(mapPanel!=null)mapPanel.onPause();super.onPause();}
    @Override protected void onDestroy(){TrackingService.removeStopListener(gpsStopped);handler.removeCallbacksAndMessages(null);if(mapPanel!=null){host.removeView(mapPanel);mapPanel.destroy();}super.onDestroy();}
}
