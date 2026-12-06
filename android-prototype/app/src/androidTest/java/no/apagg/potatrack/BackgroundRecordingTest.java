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
        context.getSharedPreferences("park-data-check",0).edit().putString("day",java.time.LocalDate.now().toString()).commit();shell("pm grant "+context.getPackageName()+" android.permission.ACCESS_COARSE_LOCATION");
        shell("pm grant "+context.getPackageName()+" android.permission.ACCESS_FINE_LOCATION");
        if(Build.VERSION.SDK_INT>=33)shell("pm grant "+context.getPackageName()+" android.permission.POST_NOTIFICATIONS");
        shell("appops set "+context.getPackageName()+" android:mock_location allow");
        LocationManager lm=(LocationManager)context.getSystemService(Context.LOCATION_SERVICE);
        lm.addTestProvider("gps",false,false,false,false,true,true,true,Criteria.POWER_LOW,Criteria.ACCURACY_FINE);lm.setTestProviderEnabled("gps",true);
        context.getSharedPreferences("state",0).edit().clear().commit();
        TrackSettings.prefs(context).edit().clear().commit();
        for(File f:TrackStore.files(context))assertTrue(f.delete());
        // Two real saved tracks exercise latest+older selection before the new session has points.
        File older=new File(TrackStore.directory(context),"spor-1700000000000.csv"),last=new File(TrackStore.directory(context),"spor-1700000001000.csv");
        try(FileWriter out=new FileWriter(older)){out.write("59,11.0003,1700000000000,1,3,1\n");}
        try(FileWriter out=new FileWriter(last)){out.write("59,11.0004,1700000001000,1,3,1\n");}
        try(ActivityScenario<MainActivity> activity=ActivityScenario.launch(MainActivity.class)){
            waitJs(activity,"typeof geometryAtlas!=='undefined'&&geometryAtlas.ready&&pota.length>5000&&document.getElementById('androidTrackSettings')!==null");
            activity.onActivity(a->{assertTrue("Map needs visible height",a.mapPanel.getHeight()>200);assertTrue(a.mapPanel.isShown());assertFalse(a.mapPanel.getSettings().getAllowFileAccess());});
            assertTrue(js(activity,"document.title").startsWith("\"POTA Kart "+BuildConfig.VERSION_NAME+" "));
            js(activity,"document.getElementById('mobileSettings').click();true");
            assertEquals("\"Bruker|Kart|Kartfarger|Spor|Hjelp\"",js(activity,"Array.from(document.querySelectorAll('#mobileSettingsContent details > summary')).map(x=>x.textContent.trim()).join('|')"));
            assertEquals("true",js(activity,"document.querySelector('#mapSettings #baseMapSelect')!==null&&document.querySelector('#desktopHelp .mapkey')!==null&&!document.getElementById('mapSettings').open"));
            js(activity,"document.getElementById('mapSettings').open=true;document.getElementById('baseMapSelect').value='topo';document.getElementById('baseMapSelect').dispatchEvent(new Event('change'));true");
            assertEquals("true",js(activity,"baseMapSelect.value==='topo'&&activeBase===baseLayers.topo&&localStorage.getItem('potaBaseMap')==='topo'"));
            js(activity,"document.getElementById('mobileSheetClose').click();true");
            assertEquals("true",js(activity,"document.body.classList.contains('mobile-layout')&&typeof PotaNative.postMessage==='function'&&typeof Android==='undefined'"));
            assertEquals("true",js(activity,"!document.querySelector('#androidTrackSettings canvas,#androidTrackSettings svg')&&!document.getElementById('androidTrackSettings').textContent.includes('Start nytt spor')"));
            waitJs(activity,"window.potaAndroidTrackState?.ids.length===1&&window.potaAndroidTrackState.ids[0]==='spor-1700000001000.csv'");
            js(activity,"document.querySelector('[data-track-id=\"spor-1700000000000.csv\"] input').click();true");
            waitJs(activity,"window.potaAndroidTrackState?.tracks===2");
            // A real park search uses the bundled catalog/shards and existing UI handlers.
            js(activity,"document.getElementById('q').value='NO-0862';document.getElementById('search').click();parkColors.set('normal','#123456');true");
            waitJs(activity,"selectedParks.has('NO-0862')");
            js(activity,"document.getElementById('mobileLocate').click();true");until(()->TrackingService.active);
            String recorded=TrackingService.currentName;
            waitJs(activity,"window.potaAndroidTrackState?.tracks===2&&window.potaAndroidTrackState.ids.includes('spor-1700000001000.csv')");
            // Pausing map following must not stop recording or create a new file.
            js(activity,"map.fire('dragstart');true");
            assertEquals("true",js(activity,"document.getElementById('locateBtn').dataset.gpsState==='paused'"));
            assertTrue(TrackingService.active);assertEquals(recorded,TrackingService.currentName);
            // Recreation destroys only the WebView, not the independent GPS service.
            activity.recreate();
            waitJs(activity,"window.potaAndroidTrackState?.tracks===2&&gpsWatchId!==null");
            assertTrue(TrackingService.active);assertEquals(recorded,TrackingService.currentName);
            assertEquals("true",js(activity,"parkColors.get('normal')==='#123456'"));
            fix(lm,11,1);until(()->TrackingService.points>=1);
            waitJs(activity,"window.potaAndroidTrackState?.tracks===2&&!window.potaAndroidTrackState.ids.includes('spor-1700000001000.csv')");
            js(activity,"document.querySelector('[data-track-id=\"spor-1700000001000.csv\"] input').click();true");
            waitJs(activity,"window.potaAndroidTrackState?.tracks===3");
            // The latest checkbox is locked; removing an older selection preserves the latest.
            assertEquals("true",js(activity,"[...document.querySelectorAll('#androidTrackList .track-row')].filter(x=>x.querySelector('input').disabled&&x.querySelector('input').checked).length===1"));
            js(activity,"document.querySelector('[data-track-id=\"spor-1700000000000.csv\"] input').click();true");
            waitJs(activity,"window.potaAndroidTrackState?.tracks===2");
            // Even an iframe sharing the asset origin cannot control native recording.
            js(activity,"(()=>{const f=document.createElement('iframe');f.srcdoc='<script>PotaNative.postMessage(JSON.stringify({command:\"gps\",enabled:false}))<'+ '/script>';document.body.append(f);return true})()");
            Thread.sleep(1000);assertTrue("Iframe must not stop GPS",TrackingService.active);
            js(activity,"PotaNative.postMessage(JSON.stringify({command:'select',id:'../not-a-track.csv',selected:true}));true");
            activity.onActivity(a->assertEquals(java.util.Set.of("spor-1700000001000.csv"),a.selectedTracks()));
            shell("input keyevent KEYCODE_HOME");shell("input keyevent KEYCODE_SLEEP");
            int first=TrackingService.points;fix(lm,11.00008,1);until(()->TrackingService.points>first);
            int before=TrackingService.points;fix(lm,11.00016,6);assertEquals(before,TrackingService.points);
            assertTrue(context.getSharedPreferences("state",0).getBoolean("afterDriving",false));
            // A traffic-light stop must not append even one point.
            fix(lm,11.00016,0);assertEquals(before,TrackingService.points);
            long walking=SystemClock.elapsedRealtime();
            for(int i=0;i<=27;i++){
                fix(lm,11.00024+i*.00008,1);
                if(SystemClock.elapsedRealtime()-walking<90_000)assertEquals("Unconfirmed walking must stay buffered",before,TrackingService.points);
            }
            until(()->TrackingService.points>before);
            assertFalse(context.getSharedPreferences("state",0).getBoolean("afterDriving",true));
            int recordedPoints=TrackingService.points;
            assertEquals("Buffered beginning must be preserved",11.00024,TrackStore.read(new File(TrackStore.directory(context),recorded)).get(before).lon(),.000001);
            // The notification stop action also turns off map GPS when the app returns.
            context.startService(new Intent(context,TrackingService.class).setAction(TrackingService.STOP));until(()->!TrackingService.active);
            File file=new File(TrackStore.directory(context),recorded);assertTrue(TrackStore.read(file).stream().anyMatch(r->r.segment()==2));
            ByteArrayOutputStream xml=new ByteArrayOutputStream();TrackStore.gpx(file,xml);var factory=DocumentBuilderFactory.newInstance();factory.setNamespaceAware(true);var doc=factory.newDocumentBuilder().parse(new ByteArrayInputStream(xml.toByteArray()));assertEquals(2,doc.getElementsByTagNameNS("http://www.topografix.com/GPX/1/1","trkseg").getLength());
            shell("input keyevent KEYCODE_WAKEUP");shell("wm dismiss-keyguard");
            shell("am start -n "+new ComponentName(context,MainActivity.class).flattenToString());Thread.sleep(500);
            assertEquals(androidx.lifecycle.Lifecycle.State.RESUMED,activity.getState());
            waitJs(activity,"gpsWatchId===null&&window.potaAndroidTrackState?.tracks===2&&window.potaAndroidTrackState.points==="+(recordedPoints+1)+"&&window.potaAndroidTrackState.segments===3");
            // GPS on/off ends a new empty recording while leaving the latest saved track visible.
            lm.setTestProviderEnabled("gps",false);
            js(activity,"document.getElementById('mobileLocate').click();true");until(()->TrackingService.active);
            waitJs(activity,"gpsWatchId!==null");
            js(activity,"document.getElementById('mobileLocate').click();true");until(()->!TrackingService.active);
            waitJs(activity,"gpsWatchId===null&&window.potaAndroidTrackState?.tracks===2&&window.potaAndroidTrackState.ids.includes('"+recorded+"')");
            activity.onActivity(a->{a.mapPanel.render(true);assertEquals(android.view.View.VISIBLE,a.mapPanel.getWindowVisibility());assertTrue(a.mapPanel.getHeight()>200);});
            waitJs(activity,"map.getZoom()>=15&&map.getCenter().distanceTo([59,11.0012])<200");
            Thread.sleep(1000);shell("screencap -p /sdcard/Download/pota-map-test.png");
            js(activity,"document.getElementById('mobileSettings').click();document.getElementById('androidTrackSettings').open=true;document.getElementById('mobilePanelContent').scrollTop=0;true");
            assertEquals("true",js(activity,"document.getElementById('infoPanel').dataset.mobileView==='settings'&&!document.getElementById('mobileSettingsContent').hidden&&document.getElementById('androidTrackSettings').getBoundingClientRect().height>100"));
            Thread.sleep(1000);shell("screencap -p /sdcard/Download/pota-prototype-test.png");
        }finally{
            context.stopService(new Intent(context,TrackingService.class));lm.removeTestProvider("gps");shell("input keyevent KEYCODE_WAKEUP");
        }
    }
}
