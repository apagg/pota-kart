package no.apagg.potatrack;

import android.annotation.SuppressLint;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.util.Log;
import android.webkit.*;
import androidx.webkit.WebViewAssetLoader;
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
    MapPanel(MainActivity activity){
        super(activity);owner=activity;setContentDescription("POTA-kart");
        WebViewAssetLoader loader=new WebViewAssetLoader.Builder().addPathHandler("/assets/",new WebViewAssetLoader.AssetsPathHandler(activity)).build();
        WebSettings s=getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setGeolocationEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);s.setJavaScriptCanOpenWindowsAutomatically(false);
        setWebViewClient(new WebViewClient(){
            @Override public WebResourceResponse shouldInterceptRequest(WebView view,WebResourceRequest request){
                Uri u=request.getUrl();WebResourceResponse local=loader.shouldInterceptRequest(u);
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
            @Override public void onReceivedError(WebView view,WebResourceRequest r,WebResourceError error){if(r.isForMainFrame())owner.message("Kartet kunne ikke åpnes. Sporopptaket er fortsatt tilgjengelig.");}
        });
        setWebChromeClient(new WebChromeClient(){
            @Override public void onGeolocationPermissionsShowPrompt(String origin,GeolocationPermissions.Callback callback){
                Uri u=Uri.parse(origin);
                if(!"https".equals(u.getScheme())||!"appassets.androidplatform.net".equals(u.getHost())){callback.invoke(origin,false,false);return;}
                if(owner.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED||owner.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED){callback.invoke(origin,true,false);return;}
                if(permission!=null)permission.invoke(permissionOrigin,false,false);
                permission=callback;permissionOrigin=origin;owner.requestPermissions(new String[]{android.Manifest.permission.ACCESS_COARSE_LOCATION,android.Manifest.permission.ACCESS_FINE_LOCATION},2);
            }
            @Override public boolean onConsoleMessage(ConsoleMessage message){if(message.messageLevel()==ConsoleMessage.MessageLevel.ERROR)Log.e("PotaMap",message.message());return true;}
        });
        loadUrl(URL);
    }
    void replyLocationPermission(){if(permission!=null){boolean allowed=owner.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED||owner.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED;permission.invoke(permissionOrigin,allowed,false);permission=null;}}
    void render(File selected,boolean fit){
        if(dead||getVisibility()!=VISIBLE||!URL.equals(getUrl()))return;
        fitPending|=fit;
        File active=TrackingService.active?new File(TrackStore.directory(owner),TrackingService.currentName):null;
        String next=stamp(selected)+"|"+stamp(active);
        if(next.equals(signature)&&!fitPending)return;signature=next;int request=++generation;
        io.execute(()->{
            try{
                JSONArray tracks=new JSONArray();
                if(selected!=null&&selected.exists())tracks.put(track(selected,active!=null&&selected.equals(active)));
                if(active!=null&&active.exists()&&!active.equals(selected))tracks.put(track(active,true));
                post(()->{
                    if(dead||request!=generation)return;
                    try{
                        JSONObject data=new JSONObject().put("tracks",tracks).put("fit",fitPending);
                        if(!URL.equals(getUrl())){signature="";return;}
                        evaluateJavascript("window.potaAndroidApplyTracks ? window.potaAndroidApplyTracks("+data+") : false",result->{if(dead||request!=generation)return;if("true".equals(result))fitPending=false;else signature="";});
                    }catch(JSONException e){signature="";owner.message("Kunne ikke vise sporet på kartet");}
                });
            }catch(Exception e){post(()->{if(!dead&&request==generation){signature="";owner.message("Kunne ikke lese sporet");}});}
        });
    }
    private static String stamp(File f){return f==null?"":f.getName()+":"+f.length()+":"+f.lastModified();}
    private static JSONObject track(File f,boolean active) throws IOException,JSONException {
        List<TrackStore.Row> rows=TrackStore.read(f);JSONArray segments=new JSONArray(),segment=null;int id=-1,step=Math.max(1,(int)Math.ceil(rows.size()/10000.0));
        for(int i=0;i<rows.size();i++){
            TrackStore.Row row=rows.get(i);boolean first=row.segment()!=id,last=i==rows.size()-1||rows.get(i+1).segment()!=row.segment();
            if(first){segment=new JSONArray();segments.put(segment);id=row.segment();}
            if(first||last||i%step==0)segment.put(new JSONArray().put(row.lat()).put(row.lon()));
        }
        return new JSONObject().put("id",f.getName()).put("active",active).put("segments",segments);
    }
    @Override public void destroy(){dead=true;generation++;io.shutdownNow();if(permission!=null){permission.invoke(permissionOrigin,false,false);permission=null;}super.destroy();}
}
