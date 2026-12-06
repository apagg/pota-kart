package no.apagg.potatrack;

import android.annotation.SuppressLint;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.util.Log;
import android.webkit.*;
import androidx.webkit.WebViewAssetLoader;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;
import org.json.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/** Packaged web map. Native tracks are pushed only to this exact local HTTPS page. */
@SuppressLint("SetJavaScriptEnabled")
final class MapPanel extends WebView {
    static final String URL="https://appassets.androidplatform.net/assets/web/index.html";
    private final MainActivity owner;
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private GeolocationPermissions.Callback permission;
    private String permissionOrigin,signature="";
    private boolean dead,fitPending;
    private int generation;
    private volatile ParkDataStore.Snapshot dataset;
    private volatile String restoreState="null";
    private final Map<String,String> rowStamps=new HashMap<>();
    private final Map<String,List<TrackStore.Row>> rowCache=new HashMap<>();
    MapPanel(MainActivity activity){
        super(activity);owner=activity;dataset=owner.dataStore==null?null:owner.dataStore.snapshot();if(dataset!=null)owner.dataStore.pin(dataset);setContentDescription("POTA-kart");
        WebViewAssetLoader loader=new WebViewAssetLoader.Builder()
            .addPathHandler("/assets/web/data/",path->dataset==null?null:owner.dataStore.open(dataset,path))
            .addPathHandler("/assets/",new WebViewAssetLoader.AssetsPathHandler(activity)).build();
        WebSettings s=getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setGeolocationEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);s.setJavaScriptCanOpenWindowsAutomatically(false);
        setWebViewClient(new WebViewClient(){
            @Override public WebResourceResponse shouldInterceptRequest(WebView view,WebResourceRequest request){
                Uri u=request.getUrl();
                if(URL.equals(u.toString()))try{
                    String html;try(InputStream input=owner.getAssets().open("web/index.html");ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] buffer=new byte[8192];int n;while((n=input.read(buffer))!=-1)out.write(buffer,0,n);html=new String(out.toByteArray(),java.nio.charset.StandardCharsets.UTF_8);}
                    String version=dataset==null?"bundled":dataset.version;
                    String boot="<script>window.potaDatasetVersion="+JSONObject.quote(version)+";window.potaDatasetRestoreState="+restoreState+";(()=>{const f=window.fetch.bind(window);window.fetch=(x,o)=>{const u=new URL(typeof x==='string'?x:x instanceof URL?x.href:x.url,location.href);if(u.origin===location.origin&&u.pathname.startsWith('/assets/web/data/')){u.searchParams.set('dataset',window.potaDatasetVersion);return f(u.href,o)}return f(x,o)}})();</script>";
                    html=html.replace("<head>","<head>"+boot);
                    return new WebResourceResponse("text/html","UTF-8",200,"OK",Map.of("Cache-Control","no-store"),new ByteArrayInputStream(html.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
                }catch(IOException e){return new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(new byte[0]));}
                WebResourceResponse local=loader.shouldInterceptRequest(u);
                // Never send a missing private asset path to a remote server.
                if(local==null&&"appassets.androidplatform.net".equals(u.getHost()))return new WebResourceResponse("text/plain","UTF-8",404,"Not found",Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));
                return local;
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request){
                Uri u=request.getUrl();if(URL.equals(u.toString()))return false;
                if("https".equals(u.getScheme()))try{owner.startActivity(new Intent(Intent.ACTION_VIEW,u));}catch(ActivityNotFoundException e){owner.message("Ingen app kan åpne lenken");}
                return true;
            }
            @Override public void onPageFinished(WebView view,String url){signature="";}
            @Override public void onReceivedError(WebView view,WebResourceRequest r,WebResourceError error){if(r.isForMainFrame())owner.message("Kartet kunne ikke åpnes. Lagrede spor er bevart på telefonen.");}
        });
        setWebChromeClient(new WebChromeClient(){
            @Override public void onGeolocationPermissionsShowPrompt(String origin,GeolocationPermissions.Callback callback){
                Uri u=Uri.parse(origin);
                if(!"https".equals(u.getScheme())||!"appassets.androidplatform.net".equals(u.getHost())){callback.invoke(origin,false,false);return;}
                if(owner.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED||owner.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED){callback.invoke(origin,true,false);return;}
                if(permission!=null)permission.invoke(permissionOrigin,false,false);
                permission=callback;permissionOrigin=origin;owner.requestMapLocationPermission();
            }
            @Override public boolean onConsoleMessage(ConsoleMessage message){if(message.messageLevel()==ConsoleMessage.MessageLevel.ERROR)Log.e("PotaMap",message.message());return true;}
        });
        if(WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)){
            WebViewCompat.addWebMessageListener(this,"PotaNative",Set.of("https://appassets.androidplatform.net"),(view,message,origin,mainFrame,reply)->{
                if(!mainFrame||!"https://appassets.androidplatform.net".equals(origin.toString())||!URL.equals(getUrl()))return;
                String json=message.getData();if(json==null||json.length()>4096)return;
                try{owner.command(new JSONObject(json));}catch(JSONException ignored){/* Only the small command schema is accepted. */}
            });
        }else owner.message("Oppdater Android System WebView for automatisk sporopptak.");
        loadUrl(URL);
    }
    void useLatestParkData(){
        if(dead||owner.dataStore==null)return;
        ParkDataStore.Snapshot next=owner.dataStore.snapshot();if(next==null||dataset!=null&&next.version.equals(dataset.version))return;
        evaluateJavascript("window.potaAndroidCaptureDatasetState ? window.potaAndroidCaptureDatasetState() : null",state->{
            if(dead)return;
            restoreState=state!=null&&state.length()<262144?state.replace("<","\\u003c").replace(">","\\u003e").replace("&","\\u0026"):"null";
            generation++;signature="";stopLoading();dataset=next;owner.dataStore.pin(next);loadUrl(URL);
        });
    }
    void replyLocationPermission(){if(permission!=null){boolean allowed=owner.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED||owner.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED;permission.invoke(permissionOrigin,allowed,false);permission=null;}}
    void invalidateTracks(){signature="";}
    void stopGps(String reason){
        if(dead)return;generation++;signature="";
        if(URL.equals(getUrl()))evaluateJavascript("window.potaAndroidStopGps && window.potaAndroidStopGps("+JSONObject.quote(reason)+")",null);
        render(false);
    }
    void render(boolean fit){
        if(dead||getVisibility()!=VISIBLE||!URL.equals(getUrl()))return;
        fitPending|=fit;
        File[] files=TrackStore.files(owner);Set<String> selected=owner.selectedTracks();
        boolean gps=owner.gpsEnabled(),active=TrackingService.active;String activeName=TrackingService.currentName,gpsToken=owner.gpsToken;
        boolean allSpeeds=TrackSettings.allSpeeds(owner),autoStop=TrackSettings.autoStop(owner),rotation=TrackSettings.rotation(owner);String optionsToken=owner.optionsToken;
        String status=TrackingService.status;Double speed=TrackingService.speed;int count=TrackingService.points;
        StringBuilder key=new StringBuilder(selected.toString()).append(optionsToken).append(allSpeeds).append(autoStop).append(rotation).append(gpsToken).append(gps).append(active).append(status).append(speed).append(count);
        for(File f:files)key.append('|').append(stamp(f));
        String dataStatus=owner.dataStore==null?"Parkdata som fulgte appen":owner.dataStore.status(dataset);key.append(dataStatus);
        String next=key.toString();if(next.equals(signature)&&!fitPending)return;signature=next;int request=++generation;
        io.execute(()->{
            try{
                JSONArray tracks=new JSONArray(),catalog=new JSONArray();String latest="";
                Set<String> names=new HashSet<>();for(File f:files)names.add(f.getName());
                rowCache.keySet().retainAll(names);rowStamps.keySet().retainAll(names);
                for(File f:files){
                    String id=f.getName(),stamp=stamp(f);
                    if(!stamp.equals(rowStamps.get(id))){rowCache.put(id,TrackStore.read(f));rowStamps.put(id,stamp);}
                    List<TrackStore.Row> rows=rowCache.get(id);boolean recording=active&&id.equals(activeName);
                    if(rows.isEmpty()&&!recording)continue;
                    boolean last=latest.isEmpty()&&!rows.isEmpty();if(last)latest=id;
                    boolean visible=last||selected.contains(id);
                    catalog.put(new JSONObject().put("id",id).put("time",Long.parseLong(id.substring(5,id.length()-4))).put("points",rows.size()).put("latest",last).put("active",recording).put("selected",visible));
                    if(visible&&!rows.isEmpty())tracks.put(track(f,rows,last));
                }
                JSONObject data=new JSONObject().put("parkDataStatus",dataStatus).put("tracks",tracks).put("catalog",catalog).put("gps",gps).put("gpsToken",gpsToken).put("optionsToken",optionsToken).put("options",new JSONObject().put("recordAllSpeeds",allSpeeds).put("autoStop",autoStop).put("screenRotation",rotation)).put("recording",active).put("status",status).put("speed",speed==null?JSONObject.NULL:speed).put("points",count);
                post(()->{
                    if(dead||request!=generation)return;
                    try{
                        data.put("fit",fitPending);
                        if(!URL.equals(getUrl())){signature="";return;}
                        evaluateJavascript("window.potaAndroidApplyTracks ? window.potaAndroidApplyTracks("+data+") : false",result->{if(dead||request!=generation)return;if("true".equals(result))fitPending=false;else signature="";});
                    }catch(JSONException e){signature="";owner.message("Kunne ikke vise sporet på kartet");}
                });
            }catch(Exception e){post(()->{if(!dead&&request==generation){signature="";owner.message("Kunne ikke lese sporet");}});}
        });
    }
    private static String stamp(File f){return f==null?"":f.getName()+":"+f.length()+":"+f.lastModified();}
    private static JSONObject track(File f,List<TrackStore.Row> rows,boolean latest) throws JSONException {
        JSONArray segments=new JSONArray(),segment=null;int id=-1,step=Math.max(1,(int)Math.ceil(rows.size()/10000.0));
        for(int i=0;i<rows.size();i++){
            TrackStore.Row row=rows.get(i);boolean first=row.segment()!=id,last=i==rows.size()-1||rows.get(i+1).segment()!=row.segment();
            if(first){segment=new JSONArray();segments.put(segment);id=row.segment();}
            if(first||last||i%step==0)segment.put(new JSONArray().put(row.lat()).put(row.lon()));
        }
        return new JSONObject().put("id",f.getName()).put("latest",latest).put("segments",segments);
    }
    @Override public void destroy(){dead=true;generation++;io.shutdownNow();if(permission!=null){permission.invoke(permissionOrigin,false,false);permission=null;}super.destroy();}
}
