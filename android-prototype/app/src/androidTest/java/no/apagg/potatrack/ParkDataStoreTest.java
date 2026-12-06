package no.apagg.potatrack;

import android.content.Context;
import androidx.lifecycle.Lifecycle;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.json.*;
import org.junit.*;
import org.junit.runner.RunWith;
import java.io.*;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.*;
import java.util.zip.GZIPOutputStream;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class ParkDataStoreTest {
    final Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
    File root;Fake remote;TestClock clock;
    static final class TestClock implements ParkDataStore.Clock {String day=LocalDate.now().toString();long time=1800000000000L;public String day(){return day;}public long millis(){return time;}}
    static final class Fake implements ParkDataStore.Remote {
        String manifest;Map<String,byte[]> objects=new HashMap<>();int reads,blobs;String broken="";
        public InputStream open(String p) throws IOException {reads++;if(p.equals("manifest.json"))return new ByteArrayInputStream(manifest.getBytes(StandardCharsets.UTF_8));blobs++;byte[] b=objects.get(p);if(b==null||p.equals(broken))throw new IOException("simulated disconnect");return new ByteArrayInputStream(b);}
    }
    static byte[] bytes(String s){return s.getBytes(StandardCharsets.UTF_8);}
    JSONObject dataset(String name,double shift) throws Exception {
        Map<String,byte[]> data=new TreeMap<>();
        for(String cc:List.of("NO","SE")){
            data.put("pota-"+cc+".json",bytes("[{\"reference\":\""+cc+"-9999\",\"name\":\""+name+"\",\"latitude\":59,\"longitude\":11}]"));
            data.put("geometries/"+cc+"-index.json",bytes("{\"schemaVersion\":1,\"country\":\""+cc+"\",\"parks\":{}}"));
            data.put("geometries/"+cc+"-overview.geojson",bytes("{\"type\":\"FeatureCollection\",\"features\":[]}"));
        }
        String geometry="{\"type\":\"Polygon\",\"coordinates\":[[["+(10.99+shift)+",58.99],["+(11.01+shift)+",58.99],["+(11.01+shift)+",59.01],["+(10.99+shift)+",59.01],["+(10.99+shift)+",58.99]]]}";
        JSONObject record=new JSONObject().put("name",name).put("geometry",new JSONObject(geometry)).put("source","fixture");
        JSONObject meta=new JSONObject().put("name",name).put("shard","NO-000.json").put("bbox",new JSONArray(List.of(10.99+shift,58.99,11.01+shift,59.01)));
        data.put("geometries/NO-index.json",bytes(new JSONObject().put("schemaVersion",1).put("country","NO").put("parks",new JSONObject().put("NO-9999",meta)).toString()));
        data.put("geometries/NO-000.json",bytes(new JSONObject().put("NO-9999",record).toString()));
        data.put("geometries/NO-overview.geojson",bytes(new JSONObject().put("type","FeatureCollection").put("features",new JSONArray().put(new JSONObject().put("type","Feature").put("properties",new JSONObject().put("reference","NO-9999")).put("geometry",new JSONObject(geometry)))).toString()));
        for(String file:List.of("oslofjorden-ostfold-test.geojson","oslofjorden-vestfold.geojson","oslofjorden-telemark.geojson"))try(InputStream in=context.getAssets().open("web/data/coastal/"+file);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);data.put("coastal/"+file,out.toByteArray());
        }
        JSONObject files=new JSONObject();StringBuilder identity=new StringBuilder();
        for(Map.Entry<String,byte[]> e:data.entrySet()){
            String hash=ParkDataStore.hex(MessageDigest.getInstance("SHA-256").digest(e.getValue()));ByteArrayOutputStream compressed=new ByteArrayOutputStream();try(GZIPOutputStream zip=new GZIPOutputStream(compressed)){zip.write(e.getValue());}
            remote.objects.put("objects/"+hash+".gz",compressed.toByteArray());files.put(e.getKey(),new JSONObject().put("sha256",hash).put("size",e.getValue().length).put("compressedSize",compressed.size()));identity.append(e.getKey()).append('\t').append(hash).append('\t').append(e.getValue().length).append('\n');
        }
        return new JSONObject().put("schemaVersion",1).put("version",ParkDataStore.hex(MessageDigest.getInstance("SHA-256").digest(bytes(identity.toString())))).put("publishedAt","2026-12-01T00:00:00Z").put("files",files);
    }
    ParkDataStore store() throws Exception{return new ParkDataStore(context,root,remote,clock);}
    String read(ParkDataStore s,ParkDataStore.Snapshot snap,String p) throws Exception {try(InputStream in=s.open(snap,p).getData();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1)out.write(b,0,n);return new String(out.toByteArray(),StandardCharsets.UTF_8);}}
    @Before public void prepare() throws Exception {root=new File(context.getCacheDir(),"dataset-test-"+System.nanoTime());remote=new Fake();clock=new TestClock();remote.manifest=dataset("Old",0).toString();context.getSharedPreferences("park-data-check",0).edit().clear().commit();}
    @After public void cleanup(){context.getSharedPreferences("park-data-check",0).edit().putString("day",LocalDate.now().toString()).commit();remove(root);}
    static void remove(File f){File[] fs=f.listFiles();if(fs!=null)for(File child:fs)remove(child);f.delete();}
    @Test public void automaticChecksAreSingleFlightAndOncePerDay() throws Exception {
        ParkDataStore s=store();java.util.concurrent.CountDownLatch first=new java.util.concurrent.CountDownLatch(1);
        s.checkAsync(first::countDown);s.checkAsync(()->fail("second concurrent check"));assertTrue(first.await(10,java.util.concurrent.TimeUnit.SECONDS));int count=remote.reads;
        s.checkAsync(()->fail("second daily check"));Thread.sleep(100);assertEquals(count,remote.reads);
        clock.day="2030-01-02";java.util.concurrent.CountDownLatch next=new java.util.concurrent.CountDownLatch(1);s.checkAsync(next::countDown);assertTrue(next.await(10,java.util.concurrent.TimeUnit.SECONDS));assertEquals(count+1,remote.reads);
    }
    @Test public void failedAutomaticCheckBacksOffButNetworkReturnAllowsRetry() throws Exception {
        ParkDataStore s=store();remote.manifest=null;java.util.concurrent.CountDownLatch done=new java.util.concurrent.CountDownLatch(1);s.checkAsync(done::countDown);assertTrue(done.await(10,java.util.concurrent.TimeUnit.SECONDS));assertFalse(s.due());s.networkAvailable();assertTrue(s.due());assertTrue(s.snapshot().bundled);
    }
    @Test public void dailyCheckReuseRestartAndPinnedVersion() throws Exception {
        ParkDataStore s=store();assertTrue(s.due());s.sync();assertFalse(s.due());String first=s.snapshot().version;int fetched=remote.blobs;s.sync();assertEquals(fetched,remote.blobs);
        clock.day="2030-01-02";assertTrue(s.due());ParkDataStore.Snapshot pinned=s.snapshot();remote.manifest=dataset("New",0).toString();s.pin(pinned);s.sync();assertEquals(4,remote.blobs-fetched);assertNotEquals(first,s.snapshot().version);assertTrue(read(s,pinned,"pota-NO.json").contains("Old"));assertTrue(read(s,s.snapshot(),"pota-NO.json").contains("New"));
        assertEquals(s.snapshot().version,store().snapshot().version);assertEquals(404,s.open(s.snapshot(),"missing.json").getStatusCode());assertFalse(s.due());
    }
    @Test public void interruptedDownloadRetainsWholePreviousSnapshot() throws Exception {
        ParkDataStore s=store();s.sync();String old=s.snapshot().version;JSONObject next=dataset("New",.05);remote.manifest=next.toString();remote.broken="objects/"+next.getJSONObject("files").getJSONObject("pota-SE.json").getString("sha256")+".gz";
        try{s.sync();fail("disconnect accepted");}catch(IOException expected){}
        assertEquals(old,s.snapshot().version);assertEquals(old,store().snapshot().version);assertTrue(read(s,s.snapshot(),"pota-NO.json").contains("Old"));
    }
    @Test public void badChecksumAndWrongVersionCannotActivate() throws Exception {
        ParkDataStore s=store();s.sync();String old=s.snapshot().version;JSONObject next=dataset("New",0);String path="objects/"+next.getJSONObject("files").getJSONObject("pota-NO.json").getString("sha256")+".gz";remote.objects.put(path,new byte[]{1,2,3});remote.manifest=next.toString();
        try{s.sync();fail("corrupt object accepted");}catch(IOException expected){}assertEquals(old,s.snapshot().version);
        next.put("version","0".repeat(64));remote.manifest=next.toString();try{s.sync();fail("wrong identity accepted");}catch(IOException expected){}assertEquals(old,s.snapshot().version);
    }
    @Test public void invalidManifestAndTraversalAreRejected() throws Exception {
        ParkDataStore s=store();String old=s.snapshot().version;JSONObject bad=dataset("New",0);bad.getJSONObject("files").put("../outside.json",bad.getJSONObject("files").getJSONObject("pota-NO.json"));remote.manifest=bad.toString();try{s.sync();fail("path accepted");}catch(IOException expected){}assertEquals(old,s.snapshot().version);
        assertFalse(ParkDataStore.safe("geometries/../pota-NO.json"));assertFalse(ParkDataStore.safe("geometries/script.js"));
    }
    @Test public void corruptActivePointerFallsBackToPrevious() throws Exception {
        ParkDataStore s=store();s.sync();String old=s.snapshot().version;remote.manifest=dataset("New",0).toString();s.sync();try(FileOutputStream out=new FileOutputStream(new File(root,"active.json"))){out.write(bytes("broken"));}assertEquals(old,store().snapshot().version);
    }
    @Test public void resumedMapUsesNewCatalogueAndBoundaryWithoutStoppingGps() throws Exception {
        ParkDataStore s=store();s.sync();Field instance=ParkDataStore.class.getDeclaredField("instance");instance.setAccessible(true);Object saved=instance.get(null);instance.set(null,s);GpsOptionsTest h=new GpsOptionsTest();h.prepare();
        // Suppress real background checks: this test drives the same atomic store with a fake server.
        context.getSharedPreferences("park-data-check",0).edit().putString("day",clock.day).commit();
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            MainActivity a=h.owner(scenario);h.waitJs(a,"typeof geometryAtlas!=='undefined'&&geometryAtlas.ready&&document.getElementById('androidParkDataStatus')!==null");
            h.js(a,"multiMode.checked=true;multiMode.dispatchEvent(new Event('change'));clearSelectedParks();map.setView([59,11],14,{animate:false});showLink(pota.find(p=>p.reference==='NO-9999'),false,false);document.getElementById('mobileLocate').click();true");h.until(()->TrackingService.active);h.fix(11,1);h.until(()->TrackingService.points>0);String track=TrackingService.currentName;
            h.waitJs(a,"selectedParks.has('NO-9999')&&gpsInsideRefs.has('NO-9999')");h.js(a,"map.fire('dragstart');true");
            scenario.moveToState(Lifecycle.State.STARTED);remote.manifest=dataset("New",.05).toString();s.sync();scenario.moveToState(Lifecycle.State.RESUMED);a=h.owner(scenario);
            h.waitJs(a,"typeof geometryAtlas!=='undefined'&&geometryAtlas.ready&&pota.find(p=>p.reference==='NO-9999')?.name==='New'&&selectedParks.has('NO-9999')&&document.getElementById('androidParkDataStatus')!==null");
            assertTrue(TrackingService.active);assertEquals(track,TrackingService.currentName);assertEquals("false",h.js(a,"gpsFollowing"));assertEquals("true",h.js(a,"potaDatasetVersion==='"+s.snapshot().version+"'"));
            h.fix(11,1);h.waitJs(a,"!gpsInsideRefs.has('NO-9999')");assertTrue(new File(TrackStore.directory(context),track).isFile());
            h.js(a,"document.getElementById('mobileSettings').click();document.getElementById('mapSettings').open=true;document.getElementById('androidParkDataStatus').scrollIntoView({block:'center'});true");
            assertEquals("true",h.js(a,"document.getElementById('androidParkDataStatus').textContent.includes('Sist kontrollert')&&document.getElementById('androidParkDataStatus').textContent.includes('Parkdata publisert')"));
            h.shell("screencap -p /sdcard/Download/pota-data-update-test.png");
        }finally{h.cleanup();instance.set(null,saved);}
    }
}
