package no.apagg.potatrack;

import android.content.Context;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.*;
import org.junit.runner.RunWith;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static org.junit.Assert.*;

/** Run on two permanently signed APKs with adb install -r between phases. */
@RunWith(AndroidJUnit4.class)
public class UpgradeTest {
    final Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
    final String track="spor-123456789.csv";
    final String rows="59.0,11.0,1700000000000,1,3.0,1.0\n59.001,11.001,1700000005000,1,3.0,1.0\n";
    final GpsOptionsTest helper=new GpsOptionsTest();
    void ready(MainActivity a) throws Exception {
        try { helper.waitJs(a,"typeof geometryAtlas!=='undefined'&&geometryAtlas.ready&&document.getElementById('androidRecordAllSpeeds')!==null"); }
        catch(AssertionError failure) {
            fail(failure.getMessage()+"; map state="+helper.js(a,"JSON.stringify({url:location.href,title:document.title,loading:document.documentElement.className,error:document.getElementById('startupError')?.textContent,status:document.getElementById('status')?.textContent,atlas:typeof geometryAtlas==='undefined'?'missing':geometryAtlas.ready,apply:typeof window.potaAndroidApplyTracks,bridge:typeof window.PotaNative,slot:!!document.getElementById('trackSettingsSlot'),tracks:!!document.getElementById('androidTrackSettings'),scripts:Array.from(document.scripts).map(x=>x.src)})"));
        }
    }
    @Test public void seed() throws Exception {
        Assume.assumeTrue("seed".equals(InstrumentationRegistry.getArguments().getString("upgradePhase")));
        assertEquals(BuildConfig.VERSION_CODE-1,context.getPackageManager().getPackageInfo(context.getPackageName(),0).getLongVersionCode());
        context.getSharedPreferences("park-data-check",0).edit().putString("day",java.time.LocalDate.now().toString()).commit();
        // Match the other instrumented tests: do not leave the startup location dialog open.
        helper.shell("pm grant "+context.getPackageName()+" android.permission.ACCESS_COARSE_LOCATION");
        helper.shell("pm grant "+context.getPackageName()+" android.permission.ACCESS_FINE_LOCATION");
        try(FileOutputStream out=new FileOutputStream(new File(TrackStore.directory(context),track))){out.write(rows.getBytes(StandardCharsets.UTF_8));out.getFD().sync();}
        assertTrue(TrackSettings.prefs(context).edit().putBoolean(TrackSettings.ALL_SPEEDS,true).putBoolean(TrackSettings.AUTO_STOP,false).commit());
        assertTrue(context.getSharedPreferences("tracks",0).edit().putStringSet("visible",Set.of(track)).commit());
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            MainActivity a=helper.owner(scenario);ready(a);
            assertEquals("true",helper.js(a,"document.getElementById('activationCallInput').value='LB6BK';document.getElementById('activationForm').requestSubmit();parkColors.set('normal','#123456');baseMapSelect.value='topo';baseMapSelect.dispatchEvent(new Event('change'));localStorage.setItem('pota-upgrade-fixture','preserve');true"));
            Thread.sleep(2000);
        }
    }
    @Test public void verify() throws Exception {
        Assume.assumeTrue("verify".equals(InstrumentationRegistry.getArguments().getString("upgradePhase")));
        assertEquals(BuildConfig.VERSION_CODE,context.getPackageManager().getPackageInfo(context.getPackageName(),0).getLongVersionCode());
        assertEquals(android.content.pm.PackageManager.PERMISSION_GRANTED,context.checkSelfPermission("android.permission.ACCESS_FINE_LOCATION"));
        File saved=new File(TrackStore.directory(context),track);
        assertEquals(rows,new String(java.nio.file.Files.readAllBytes(saved.toPath()),StandardCharsets.UTF_8));
        assertEquals(2,TrackStore.read(saved).size());assertTrue(TrackSettings.allSpeeds(context));assertFalse(TrackSettings.autoStop(context));
        assertEquals(Set.of(track),context.getSharedPreferences("tracks",0).getStringSet("visible",Set.of()));
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            MainActivity a=helper.owner(scenario);helper.waitJs(a,"typeof geometryAtlas!=='undefined'&&geometryAtlas.ready&&document.getElementById('androidRecordAllSpeeds')!==null&&document.getElementById('androidParkDataStatus')!==null&&typeof potaDatasetVersion==='string'");
            assertEquals("true",helper.js(a,"localStorage.getItem('pota-upgrade-fixture')==='preserve'&&JSON.parse(localStorage.getItem('pota-activated-parks-v1')).calls.includes('LB6BK')&&document.getElementById('activationCalls').textContent.includes('LB6BK')&&parkColors.get('normal')==='#123456'&&baseMapSelect.value==='topo'&&document.getElementById('androidRecordAllSpeeds').checked&&!document.getElementById('androidAutoStop').checked"));
            assertEquals("true",helper.js(a,"document.querySelector('#androidTrackSettings').textContent.includes('Spor')"));
        }
    }
}
