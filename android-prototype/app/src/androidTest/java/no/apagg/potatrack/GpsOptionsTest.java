package no.apagg.potatrack;
import android.content.*;
import android.content.pm.ActivityInfo;
import android.location.*;
import android.os.*;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.*;
import org.junit.runner.RunWith;
import java.io.*;
import java.lang.reflect.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class GpsOptionsTest {
    final Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
    LocationManager lm;
    void shell(String command) throws Exception {try(ParcelFileDescriptor fd=InstrumentationRegistry.getInstrumentation().getUiAutomation().executeShellCommand(command);FileInputStream in=new FileInputStream(fd.getFileDescriptor())){while(in.read()!=-1){}}}
    void until(java.util.function.BooleanSupplier condition) throws Exception {long end=SystemClock.elapsedRealtime()+20000;while(!condition.getAsBoolean()&&SystemClock.elapsedRealtime()<end)Thread.sleep(100);assertTrue(condition.getAsBoolean());}
    String js(MainActivity a,String script) throws Exception {AtomicReference<String> result=new AtomicReference<>();CountDownLatch done=new CountDownLatch(1);InstrumentationRegistry.getInstrumentation().runOnMainSync(()->a.mapPanel.evaluateJavascript(script,value->{result.set(value);done.countDown();}));assertTrue(done.await(10,TimeUnit.SECONDS));return result.get();}
    MainActivity owner(ActivityScenario<MainActivity> scenario){AtomicReference<MainActivity> ref=new AtomicReference<>();scenario.onActivity(ref::set);return ref.get();}
    void waitJs(MainActivity a,String script) throws Exception {long end=SystemClock.elapsedRealtime()+90000;while(SystemClock.elapsedRealtime()<end){if("true".equals(js(a,script)))return;Thread.sleep(500);}fail(script);}
    void fix(double lon,float speed) throws Exception {Location l=new Location("gps");l.setLatitude(59);l.setLongitude(lon);l.setAccuracy(3);l.setSpeed(speed);l.setTime(System.currentTimeMillis());l.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());lm.setTestProviderLocation("gps",l);Thread.sleep(3500);}
    void homeAndSleep() throws Exception {shell("input keyevent KEYCODE_HOME");shell("input keyevent KEYCODE_SLEEP");}
    void wake() throws Exception {shell("input keyevent KEYCODE_WAKEUP");shell("wm dismiss-keyguard");shell("am start -n "+new ComponentName(context,MainActivity.class).flattenToString());}
    @Before public void prepare() throws Exception {
        context.getSharedPreferences("park-data-check",0).edit().putString("day",java.time.LocalDate.now().toString()).commit();shell("pm grant "+context.getPackageName()+" android.permission.ACCESS_COARSE_LOCATION");shell("pm grant "+context.getPackageName()+" android.permission.ACCESS_FINE_LOCATION");
        if(Build.VERSION.SDK_INT>=33)shell("pm grant "+context.getPackageName()+" android.permission.POST_NOTIFICATIONS");
        shell("appops set "+context.getPackageName()+" android:mock_location allow");
        TrackSettings.prefs(context).edit().clear().commit();context.getSharedPreferences("state",0).edit().clear().commit();
        lm=(LocationManager)context.getSystemService(Context.LOCATION_SERVICE);lm.addTestProvider("gps",false,false,false,false,true,true,true,Criteria.POWER_LOW,Criteria.ACCURACY_FINE);lm.setTestProviderEnabled("gps",true);
    }
    @After public void cleanup() throws Exception {context.stopService(new Intent(context,TrackingService.class));until(()->!TrackingService.active);TrackSettings.prefs(context).edit().clear().commit();lm.removeTestProvider("gps");shell("input keyevent KEYCODE_WAKEUP");}
    // Age the real production clock state, rather than changing the 30-minute setting.
    // The production handler/AlarmManager then gets the final few seconds with screen off.
    void ageDeadline(String field,long remaining) throws Exception {
        AtomicReference<Exception> failure=new AtomicReference<>();InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{try{
            Field instance=TrackingService.class.getDeclaredField("instance");instance.setAccessible(true);Object service=instance.get(null);
            Field watchdog=TrackingService.class.getDeclaredField("watchdog");watchdog.setAccessible(true);Object policy=watchdog.get(service);
            Field clock=GpsAutoStopPolicy.class.getDeclaredField(field);clock.setAccessible(true);clock.setLong(policy,SystemClock.elapsedRealtime()-GpsAutoStopPolicy.TIMEOUT_MS+remaining);
            Method cancel=TrackingService.class.getDeclaredMethod("cancelTimeout");cancel.setAccessible(true);cancel.invoke(service);
            Method arm=TrackingService.class.getDeclaredMethod("armTimeout");arm.setAccessible(true);arm.invoke(service);
        }catch(Exception e){failure.set(e);}});if(failure.get()!=null)throw failure.get();
    }
    @Test public void settingsPersistDrivingRecordsAndIdleStopsBackgroundGps() throws Exception {
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            MainActivity a=owner(scenario);waitJs(a,"document.getElementById('androidAutoStop')!==null");
            assertEquals("true",js(a,"!document.getElementById('androidRecordAllSpeeds').checked&&document.getElementById('androidAutoStop').checked"));
            js(a,"document.getElementById('androidRecordAllSpeeds').click();document.getElementById('androidAutoStop').click();true");
            until(()->TrackSettings.allSpeeds(context)&&!TrackSettings.autoStop(context));
            scenario.recreate();a=owner(scenario);waitJs(a,"document.getElementById('androidRecordAllSpeeds')?.checked&&!document.getElementById('androidAutoStop').checked");
            js(a,"document.getElementById('mobileLocate').click();true");until(()->TrackingService.active);
            fix(11,1);fix(11.0005,8);until(()->TrackingService.points>=2);
            File saved=new File(TrackStore.directory(context),TrackingService.currentName);
            js(a,"document.getElementById('androidRecordAllSpeeds').click();true");until(()->!TrackSettings.allSpeeds(context));fix(11.00058,1);until(()->TrackingService.points>=3);
            assertTrue(TrackStore.read(saved).get(2).segment()>TrackStore.read(saved).get(1).segment());
            ageDeadline("lastMovement",-1000);Thread.sleep(1500);assertTrue("Disabled auto-stop must leave GPS running",TrackingService.active);
            js(a,"document.getElementById('androidAutoStop').click();true");until(()->TrackSettings.autoStop(context));Thread.sleep(500);assertTrue("Enabling starts a fresh 30-minute window",TrackingService.active);
            js(a,"PotaNative.postMessage(JSON.stringify({command:'setting',key:'unexpected',enabled:true}));true");assertFalse(TrackSettings.prefs(context).contains("unexpected"));
            int points=TrackStore.read(saved).size();ageDeadline("lastMovement",4000);homeAndSleep();until(()->!TrackingService.active);
            assertTrue(TrackingService.status.contains("uten bevegelse"));
            assertEquals("true",js(a,"gpsWatchId===null"));assertEquals(points,TrackStore.read(saved).size());
            wake();waitJs(a,"document.getElementById('mobileLocate').getAttribute('aria-pressed')==='false'&&gpsWatchId===null&&document.getElementById('androidTrackStatus').textContent.includes('uten bevegelse')");
            Thread.sleep(1000);assertFalse(TrackingService.active);
        }
    }
    @Test public void restoresViewAndRetriesGpsWithoutRestart() throws Exception {
        context.getSharedPreferences("state",0).edit().clear().commit();
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            MainActivity a=owner(scenario);waitJs(a,"document.getElementById('androidScreenRotation')!==null");
            assertEquals("true",js(a,"!document.getElementById('androidScreenRotation').checked"));
            scenario.onActivity(activity->assertEquals(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,activity.getRequestedOrientation()));
            js(a,"document.getElementById('androidScreenRotation').click();true");until(()->TrackSettings.rotation(context));
            js(a,"document.getElementById('mobileLocate').click();true");until(()->TrackingService.active);
            fix(11,1);until(()->TrackingService.points>0);
            String track=TrackingService.currentName;
            js(a,"multiMode.checked=false;multiMode.dispatchEvent(new Event('change'));showLink(pota.find(park=>park.reference==='NO-3198'),false,false);gpsFollowing=false;syncGpsControl();map.setView([59.2,10.8],13.5,{animate:false});true");
            waitJs(a,"JSON.parse(localStorage.getItem('pota-android-view-v1'))?.last==='NO-3198'");
            scenario.recreate();a=owner(scenario);
            waitJs(a,"document.getElementById('androidScreenRotation')?.checked&&Math.abs(map.getCenter().lat-59.2)<.001&&Math.abs(map.getCenter().lng-10.8)<.001&&map.getZoom()===13.5&&!multiMode.checked&&lastSelectedRef==='NO-3198'&&gpsWatchId!==null&&gpsFollowing===false");
            assertTrue(TrackingService.active);assertEquals(track,TrackingService.currentName);
            scenario.onActivity(activity->assertEquals(ActivityInfo.SCREEN_ORIENTATION_USER,activity.getRequestedOrientation()));
            int count=TrackingService.points;
            lm.setTestProviderEnabled("gps",false);
            until(()->TrackingService.status.contains("GPS er slått av"));
            assertTrue(TrackingService.active);
            assertEquals(track,TrackingService.currentName);
            assertEquals(count,TrackingService.points);
            lm.setTestProviderEnabled("gps",true);
            js(a,"document.getElementById('androidRetryGps').click();true");fix(11.0001,1);fix(11.0002,1);until(()->TrackingService.points>count);
            assertEquals(track,TrackingService.currentName);
            js(a,"document.getElementById('androidScreenRotation').click();true");until(()->!TrackSettings.rotation(context));
            scenario.onActivity(activity->assertEquals(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,activity.getRequestedOrientation()));
        }
    }
    @Test public void noSignalStopsWithScreenOffAndStaleAlarmNeverRestartsGps() throws Exception {
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            MainActivity a=owner(scenario);waitJs(a,"document.getElementById('androidAutoStop')!==null");
            js(a,"document.getElementById('mobileLocate').click();true");until(()->TrackingService.active);fix(11,1);until(()->TrackingService.points>0);
            File saved=new File(TrackStore.directory(context),TrackingService.currentName);int count=TrackStore.read(saved).size();
            waitJs(a,"document.querySelector('#androidTrackSettings #androidExportDiagnostics')?.textContent==='Eksporter diagnoselogg'");
            lm.setTestProviderEnabled("gps",false);ageDeadline("lastSignal",4000);homeAndSleep();until(()->!TrackingService.active);
            until(()->{
                try{
                    String log=new String(GpsLog.snapshot(context.getFilesDir()),java.nio.charset.StandardCharsets.UTF_8);
                    return log.contains("Stopp: NO_SIGNAL") && log.contains("til_stopp_s=0")
                        && log.contains("nøyaktighet_m=") && log.contains("forkastet=")
                        && !log.contains("59.0,11.0");
                }catch(IOException e){return false;}
            });
            assertTrue(TrackingService.status.contains("uten brukbart signal"));assertEquals("true",js(a,"gpsWatchId===null"));assertEquals(count,TrackStore.read(saved).size());
            context.sendBroadcast(new Intent(context,TrackingService.TimeoutReceiver.class).setAction("no.apagg.potatrack.CHECK_TIMEOUT"));Thread.sleep(500);assertFalse(TrackingService.active);
            wake();waitJs(a,"gpsWatchId===null&&document.getElementById('androidTrackStatus').textContent.includes('uten brukbart signal')");
        }
    }
}
