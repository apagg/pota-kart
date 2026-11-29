package no.apagg.potatrack;
import android.content.*;
import android.location.*;
import android.os.*;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.*;
import org.junit.runner.RunWith;
import java.io.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import javax.xml.parsers.DocumentBuilderFactory;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class BackgroundRecordingTest {
    Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
    void shell(String s) throws Exception {try(ParcelFileDescriptor fd=InstrumentationRegistry.getInstrumentation().getUiAutomation().executeShellCommand(s);FileInputStream in=new FileInputStream(fd.getFileDescriptor())){while(in.read()!=-1){}}}
    void until(java.util.function.BooleanSupplier condition) throws Exception {long end=SystemClock.elapsedRealtime()+20000;while(!condition.getAsBoolean()&&SystemClock.elapsedRealtime()<end)Thread.sleep(100);assertTrue(condition.getAsBoolean());}
    String js(ActivityScenario<MainActivity> activity,String script) throws Exception {AtomicReference<String> result=new AtomicReference<>();CountDownLatch done=new CountDownLatch(1);activity.onActivity(a->a.mapPanel.evaluateJavascript(script,value->{result.set(value);done.countDown();}));assertTrue(done.await(10,TimeUnit.SECONDS));return result.get();}
    void waitJs(ActivityScenario<MainActivity> activity,String script) throws Exception {long end=SystemClock.elapsedRealtime()+90000;while(SystemClock.elapsedRealtime()<end){if("true".equals(js(activity,script)))return;Thread.sleep(500);}fail("Map condition timed out: "+script);}
    void fix(LocationManager lm,double lon,float speed) throws Exception {Location l=new Location("gps");l.setLatitude(59);l.setLongitude(lon);l.setAccuracy(3);l.setSpeed(speed);l.setTime(System.currentTimeMillis());l.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());lm.setTestProviderLocation("gps",l);Thread.sleep(3500);}
    @Test public void recordsWithScreenOffPausesAndExports() throws Exception {
        shell("pm grant "+context.getPackageName()+" android.permission.ACCESS_COARSE_LOCATION");
        shell("pm grant "+context.getPackageName()+" android.permission.ACCESS_FINE_LOCATION");
        if(Build.VERSION.SDK_INT>=33)shell("pm grant "+context.getPackageName()+" android.permission.POST_NOTIFICATIONS");
        shell("appops set "+context.getPackageName()+" android:mock_location allow");
        LocationManager lm=(LocationManager)context.getSystemService(Context.LOCATION_SERVICE);
        lm.addTestProvider("gps",false,false,false,false,true,true,true,Criteria.POWER_LOW,Criteria.ACCURACY_FINE);lm.setTestProviderEnabled("gps",true);
        try(ActivityScenario<MainActivity> activity=ActivityScenario.launch(MainActivity.class)){
            waitJs(activity,"typeof geometryAtlas!=='undefined'&&geometryAtlas.ready&&pota.length>5000&&typeof window.potaAndroidApplyTracks==='function'");
            activity.onActivity(a->{assertTrue("Map needs visible height",a.mapPanel.getHeight()>200);assertTrue(a.mapPanel.isShown());});
            assertTrue(js(activity,"document.title").contains("0.13.0"));
            assertEquals("true",js(activity,"document.body.classList.contains('mobile-layout')"));
            assertEquals("true",js(activity,"typeof Android==='undefined'"));
            // A real park search uses the bundled catalog/shards and existing UI handlers.
            js(activity,"document.getElementById('q').value='NO-0862';document.getElementById('search').click();true");
            waitJs(activity,"selectedParks.has('NO-0862')");
            js(activity,"parkColors.set('normal','#123456');true");
            activity.onActivity(a->{assertFalse(a.mapPanel.getSettings().getAllowFileAccess());a.showTracks();a.startRecording();});until(()->TrackingService.active);
            fix(lm,11,1);until(()->TrackingService.points>=1);
            activity.onActivity(a->a.showMap(false));
            waitJs(activity,"window.potaAndroidTrackState?.points>=1");
            assertEquals("true",js(activity,"parkColors.get('normal')==='#123456'"));
            shell("input keyevent KEYCODE_HOME");shell("input keyevent KEYCODE_SLEEP");
            int first=TrackingService.points;fix(lm,11.00008,1);until(()->TrackingService.points>first);
            int before=TrackingService.points;fix(lm,11.00016,6);assertEquals(before,TrackingService.points);
            fix(lm,11.00024,1);until(()->TrackingService.points>before);
            context.startService(new Intent(context,TrackingService.class).setAction(TrackingService.STOP));until(()->!TrackingService.active);
            File file=new File(TrackStore.directory(context),TrackingService.currentName);assertTrue(TrackStore.read(file).stream().anyMatch(r->r.segment()==2));
            ByteArrayOutputStream xml=new ByteArrayOutputStream();TrackStore.gpx(file,xml);var factory=DocumentBuilderFactory.newInstance();factory.setNamespaceAware(true);var doc=factory.newDocumentBuilder().parse(new ByteArrayInputStream(xml.toByteArray()));assertEquals(2,doc.getElementsByTagNameNS("http://www.topografix.com/GPX/1/1","trkseg").getLength());
            shell("input keyevent KEYCODE_WAKEUP");shell("wm dismiss-keyguard");
            shell("am start -n "+new ComponentName(context,MainActivity.class).flattenToString());Thread.sleep(500);
            assertEquals(androidx.lifecycle.Lifecycle.State.RESUMED,activity.getState());
            activity.onActivity(a->{a.refreshFiles();a.showSelected();a.showMap(true);assertEquals(android.view.View.VISIBLE,a.mapPanel.getWindowVisibility());assertTrue(a.mapPanel.getHeight()>200);});
            waitJs(activity,"window.potaAndroidTrackState?.points===3&&window.potaAndroidTrackState?.segments===2&&map.getZoom()>=16&&map.getCenter().distanceTo([59,11.00012])<100");
            Thread.sleep(1000);shell("screencap -p /sdcard/Download/pota-map-test.png");
            activity.onActivity(a->{a.showTracks();assertTrue(a.tracksVisible());});Thread.sleep(1000);shell("screencap -p /sdcard/Download/pota-prototype-test.png");
        }finally{
            context.stopService(new Intent(context,TrackingService.class));lm.removeTestProvider("gps");shell("input keyevent KEYCODE_WAKEUP");
        }
    }
}
