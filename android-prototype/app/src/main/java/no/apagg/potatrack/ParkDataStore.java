package no.apagg.potatrack;

import android.content.Context;
import android.util.AtomicFile;
import android.webkit.WebResourceResponse;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.GZIPInputStream;

/** Immutable data snapshots; publication is one atomic pointer after every object is verified. */
final class ParkDataStore {
    private static ParkDataStore instance;
    static synchronized ParkDataStore get(Context c) throws IOException {if(instance==null)instance=new ParkDataStore(c);return instance;}
    static final String BASE="https://raw.githubusercontent.com/apagg/pota-kart/develop/park-data/";
    static final long MAX_FILE=64L*1024*1024,MAX_TOTAL=512L*1024*1024;
    interface Remote { InputStream open(String relative) throws IOException; }
    interface Clock { long millis(); String day(); }
    static final Clock SYSTEM=new Clock(){public long millis(){return android.os.SystemClock.elapsedRealtime();}public String day(){return LocalDate.now().toString();}};
    static final Remote HTTP=path->{
        URL url=new URL(BASE+path);HttpURLConnection c=(HttpURLConnection)url.openConnection();
        c.setConnectTimeout(20000);c.setReadTimeout(60000);c.setInstanceFollowRedirects(false);c.setRequestProperty("Accept-Encoding","identity");c.setRequestProperty("User-Agent","POTA-Kart/"+BuildConfig.VERSION_NAME);
        if(c.getResponseCode()!=200){c.disconnect();throw new IOException("HTTP-feil ved dataoppdatering");}
        return new FilterInputStream(c.getInputStream()){@Override public void close() throws IOException {try{super.close();}finally{c.disconnect();}}};
    };
    static final class Snapshot {
        final String version,published;final Map<String,JSONObject> files;final boolean bundled;
        Snapshot(JSONObject json,boolean bundled) throws JSONException,IOException {
            if(json.getInt("schemaVersion")!=1)throw new IOException("Ukjent dataformat");
            version=json.getString("version");published=json.getString("publishedAt");
            if(!version.matches("[0-9a-f]{64}")||published.length()>80)throw new IOException("Ugyldig dataversjon");
            JSONObject list=json.getJSONObject("files");if(list.length()>4096||list.length()<6)throw new IOException("Ugyldig filoversikt");
            Map<String,JSONObject> out=new HashMap<>();long total=0;
            for(Iterator<String> it=list.keys();it.hasNext();){String path=it.next();JSONObject m=list.getJSONObject(path);long n=m.getLong("size"),z=m.getLong("compressedSize");
                if(!safe(path)||!m.getString("sha256").matches("[0-9a-f]{64}")||n<1||n>MAX_FILE||z<1||z>MAX_FILE)throw new IOException("Ugyldig datafil");
                total+=n;out.put(path,m);
            }
            if(total>MAX_TOTAL)throw new IOException("Datasettet er for stort");
            for(String cc:List.of("NO","SE"))for(String p:List.of("pota-"+cc+".json","geometries/"+cc+"-index.json","geometries/"+cc+"-overview.geojson"))if(!out.containsKey(p))throw new IOException("Datasettet mangler obligatoriske filer");
            try {
                StringBuilder identity=new StringBuilder();for(String p:new TreeSet<>(out.keySet())){JSONObject m=out.get(p);identity.append(p).append('\t').append(m.getString("sha256")).append('\t').append(m.getLong("size")).append('\n');}
                if(!version.equals(hex(MessageDigest.getInstance("SHA-256").digest(identity.toString().getBytes(StandardCharsets.UTF_8)))))throw new IOException("Datasettets versjon og filer stemmer ikke");
            }catch(java.security.NoSuchAlgorithmException impossible){throw new IOException(impossible);}
            files=Collections.unmodifiableMap(out);this.bundled=bundled;
        }
    }
    final Context context;final File root,objects;final Remote remote;final Clock clock;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private volatile Snapshot active,pinned;final Snapshot bundled;
    private volatile boolean busy;private volatile String message="";private volatile long retryAfter;
    ParkDataStore(Context c) throws IOException {this(c,new File(c.getFilesDir(),"park-data"),HTTP,SYSTEM);}
    ParkDataStore(Context c,File directory,Remote remote,Clock clock) throws IOException {
        context=c.getApplicationContext();root=directory;objects=new File(root,"objects");this.remote=remote;this.clock=clock;
        if(!objects.isDirectory()&&!objects.mkdirs())throw new IOException("Kunne ikke opprette datalager");
        try(InputStream in=context.getAssets().open("web/bundled-dataset.json")){bundled=new Snapshot(new JSONObject(read(in,2*1024*1024)),true);}catch(JSONException e){throw new IOException(e);}
        active=load("active.json");if(active==null)active=load("previous.json");if(active==null)active=bundled;prune(active);
    }
    static boolean safe(String p){return p.matches("(?:pota-(?:NO|SE)\\.json|(?:geometries|coastal|hvaler|kulturminner)/[A-Za-z0-9_-]+\\.(?:json|geojson))");}
    private Snapshot load(String name){try(InputStream in=new AtomicFile(new File(root,name)).openRead()){
        Snapshot s=new Snapshot(new JSONObject(read(in,2*1024*1024)),false);for(JSONObject m:s.files.values()){File f=object(m);if(!f.isFile()||f.length()!=m.getLong("size"))return null;}return s;
    }catch(Exception e){return null;}}
    private File object(JSONObject m) throws JSONException {return new File(objects,m.getString("sha256"));}
    Snapshot snapshot(){return active;}
    void pin(Snapshot snapshot){pinned=snapshot;}
    String status(Snapshot shown){
        String checked=context.getSharedPreferences("park-data-check",0).getString("day","");
        String text=shown.bundled?"Parkdata som fulgte appen":"Parkdata publisert "+shown.published.substring(0,Math.min(10,shown.published.length()));
        if(!checked.isEmpty())text+=" · Sist kontrollert "+checked;
        if(!active.version.equals(shown.version))text+=". Nye data er lastet ned og tas i bruk når kartet åpnes igjen.";
        return text+(message.isEmpty()?"":". "+message);
    }
    void networkAvailable(){retryAfter=0;}
    boolean due(){return !clock.day().equals(context.getSharedPreferences("park-data-check",0).getString("day",""))&&clock.millis()>=retryAfter;}
    synchronized void checkAsync(Runnable done){
        if(busy||!due())return;busy=true;message="Kontrollerer parkdata…";
        worker.execute(()->{try{sync();message="";}catch(Exception e){message="Oppdateringskontrollen kunne ikke fullføres – lagrede parkdata brukes";retryAfter=clock.millis()+15*60*1000;}finally{busy=false;done.run();}});
    }
    // Synchronous core is used by the worker and deterministic instrumentation tests.
    void sync() throws Exception {
        String raw;try(InputStream in=remote.open("manifest.json")){raw=read(in,2*1024*1024);}
        Snapshot next=new Snapshot(new JSONObject(raw),false);
        if(!next.version.equals(active.version)){
            for(Map.Entry<String,JSONObject> entry:next.files.entrySet()){
                String path=entry.getKey();JSONObject meta=entry.getValue();File target=object(meta);
                if(target.isFile()&&target.length()==meta.getLong("size")&&hash(target).equals(meta.getString("sha256")))continue;
                JSONObject local=bundled.files.get(path);boolean reuse=local!=null&&local.getString("sha256").equals(meta.getString("sha256"));
                try(InputStream in=reuse?context.getAssets().open("web/data/"+path):new GZIPInputStream(limited(remote.open("objects/"+meta.getString("sha256")+".gz"),meta.getLong("compressedSize")))){install(in,target,meta);}
            }
            Snapshot old=active;
            if(!old.bundled)write(new AtomicFile(new File(root,"previous.json")),toJson(old).toString().getBytes(StandardCharsets.UTF_8));
            write(new AtomicFile(new File(root,"active.json")),raw.getBytes(StandardCharsets.UTF_8));active=next;
        }
        if(!context.getSharedPreferences("park-data-check",0).edit().putString("day",clock.day()).commit())throw new IOException("Kunne ikke lagre oppdateringsdato");
        prune(pinned);retryAfter=0;
    }
    private static JSONObject toJson(Snapshot s) throws JSONException {return new JSONObject().put("schemaVersion",1).put("version",s.version).put("publishedAt",s.published).put("files",new JSONObject(s.files));}
    private static InputStream limited(InputStream source,long limit) {
        return new FilterInputStream(source) {
            long count;
            @Override public int read() throws IOException {int value=in.read();if(value!=-1&&++count>limit)throw new IOException("Komprimert datafil for stor");return value;}
            @Override public int read(byte[] b,int offset,int length) throws IOException {int n=in.read(b,offset,(int)Math.min(length,Math.max(1,limit-count+1)));if(n>0){count+=n;if(count>limit)throw new IOException("Komprimert datafil for stor");}return n;}
        };
    }
    private static void install(InputStream in,File target,JSONObject meta) throws Exception {
        File temp=new File(target.getPath()+".part");MessageDigest hash=MessageDigest.getInstance("SHA-256");long count=0;
        try(FileOutputStream out=new FileOutputStream(temp)){
            byte[] buffer=new byte[32768];int n;while((n=in.read(buffer))!=-1){count+=n;if(count>meta.getLong("size")||count>MAX_FILE)throw new IOException("Datafil for stor");hash.update(buffer,0,n);out.write(buffer,0,n);}out.getFD().sync();
            if(count!=meta.getLong("size")||!hex(hash.digest()).equals(meta.getString("sha256")))throw new IOException("Feil kontrollsum");
        }catch(Exception e){temp.delete();throw e;}
        if(target.exists()&&!target.delete()){temp.delete();throw new IOException("Kunne ikke erstatte datafil");}
        if(!temp.renameTo(target)){temp.delete();throw new IOException("Kunne ikke lagre datafil");}
    }
    WebResourceResponse open(Snapshot s,String path){
        try{
            JSONObject meta=s.files.get(path);if(meta==null)throw new IOException("Ikke i datasettet");
            InputStream in=s.bundled?context.getAssets().open("web/data/"+path):new FileInputStream(object(meta));
            return new WebResourceResponse("application/json","UTF-8",200,"OK",Map.of("Cache-Control","no-store"),in);
        }catch(Exception e){return new WebResourceResponse("text/plain","UTF-8",404,"Not found",Map.of("Cache-Control","no-store"),new ByteArrayInputStream(new byte[0]));}
    }
    private void prune(Snapshot pinned) {
        Set<String> keep=new HashSet<>();for(Snapshot s:new Snapshot[]{active,load("previous.json"),pinned})if(s!=null&&!s.bundled)for(JSONObject m:s.files.values())keep.add(m.optString("sha256"));
        File[] fs=objects.listFiles();if(fs!=null)for(File f:fs)if(!keep.contains(f.getName()))f.delete();
    }
    private static void write(AtomicFile file,byte[] bytes) throws IOException {FileOutputStream out=file.startWrite();try{out.write(bytes);file.finishWrite(out);}catch(Exception e){file.failWrite(out);throw new IOException(e);}}
    private static String read(InputStream in,int limit) throws IOException {ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[16384];int n;while((n=in.read(b))!=-1){if(out.size()+n>limit)throw new IOException("Manifest for stort");out.write(b,0,n);}return new String(out.toByteArray(),StandardCharsets.UTF_8);}
    static String hash(File file) throws Exception {MessageDigest m=MessageDigest.getInstance("SHA-256");try(InputStream in=new FileInputStream(file)){byte[] b=new byte[32768];int n;while((n=in.read(b))!=-1)m.update(b,0,n);}return hex(m.digest());}
    static String hex(byte[] b){StringBuilder s=new StringBuilder();for(byte x:b)s.append(String.format(java.util.Locale.ROOT,"%02x",x&255));return s.toString();}
}
