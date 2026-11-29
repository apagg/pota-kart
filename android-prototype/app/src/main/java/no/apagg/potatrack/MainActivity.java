package no.apagg.potatrack;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

public final class MainActivity extends Activity {
    private TextView status;
    private LinearLayout list;
    private TrackView preview;
    private File selected,exporting;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable tick=new Runnable(){public void run(){updateStatus();handler.postDelayed(this,1000);}};
    private String listed="";
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        if(!TrackingService.active&&getSharedPreferences("state",0).getBoolean("interrupted",false)){TrackingService.status="Forrige opptak ble avbrutt. Lagrede punkter er bevart.";getSharedPreferences("state",0).edit().putBoolean("interrupted",false).apply();}
        if(b!=null){String exportName=b.getString("exporting");if(exportName!=null&&exportName.matches("spor-[0-9]+\\.csv"))exporting=new File(TrackStore.directory(this),exportName);String n=b.getString("selected");if(n!=null&&n.matches("spor-[0-9]+\\.csv"))selected=new File(TrackStore.directory(this),n);}
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(18),dp(12),dp(18),dp(12));root.setBackgroundColor(Color.rgb(247,249,252));
        root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(dp(18)+i.getSystemWindowInsetLeft(),dp(12)+i.getSystemWindowInsetTop(),dp(18)+i.getSystemWindowInsetRight(),dp(12)+i.getSystemWindowInsetBottom());return i;});
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.addView(root);setContentView(scroll);
        TextView title=new TextView(this);title.setText("POTA Spor 0.1.0");title.setTextSize(25);title.setTextColor(Color.rgb(20,50,82));root.addView(title);
        text(root,"Android-prototype · GPS og batteritest\nRegistrerer under 10 km/t. Opptaket fortsetter med skjermen av når du har startet det her.");
        status=text(root,"");status.setTextSize(17);status.setPadding(0,dp(16),0,dp(12));
        button(root,"Start nytt spor",v->startRecording());
        button(root,"Stopp og lagre",v->{startService(new Intent(this,TrackingService.class).setAction(TrackingService.STOP));handler.postDelayed(()->{refreshFiles();updateStatus();},300);});
        text(root,"Lagrede spor – velg et spor");list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);root.addView(list);
        preview=new TrackView(this);root.addView(preview,new LinearLayout.LayoutParams(-1,dp(230)));
        button(root,"Vis / oppdater valgt spor",v->showSelected());
        button(root,"Eksporter valgt spor som GPX",v->{if(selected==null){message("Velg et spor først");return;}exporting=selected;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/gpx+xml").putExtra(Intent.EXTRA_TITLE,selected.getName().replace(".csv",".gpx"));startActivityForResult(i,2);});
        button(root,"Slett valgt spor",v->{if(selected==null)return;if(TrackingService.active&&selected.getName().equals(TrackingService.currentName)){message("Stopp opptaket før du sletter sporet");return;}File deleting=selected;new AlertDialog.Builder(this).setTitle("Slette valgt spor?").setMessage("Dette fjerner sporet fra denne telefonen.").setNegativeButton("Avbryt",null).setPositiveButton("Slett",(d,w)->{if(!deleting.delete())message("Kunne ikke slette sporet");else{selected=null;preview.rows=List.of();preview.invalidate();refreshFiles();}}).show();});
        text(root,"Prototypen viser sporets form uten bakgrunnskart. Hele POTA-kartet integreres etter GPS-testen.\n\nSporet lagres på telefonen. Avinstallering sletter lokale spor – eksporter dem først. Tvangsstopp og omstart av telefonen starter ikke opptak automatisk.");
        refreshFiles();showSelected();
    }
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    TextView text(LinearLayout root,String s){TextView t=new TextView(this);t.setText(s);t.setTextSize(15);t.setPadding(0,dp(8),0,dp(8));root.addView(t);return t;}
    void button(LinearLayout root,String s,View.OnClickListener click){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setMinHeight(dp(48));b.setOnClickListener(click);root.addView(b,new LinearLayout.LayoutParams(-1,-2));}
    void message(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    void startRecording(){
        if(TrackingService.active){message("Et opptak pågår allerede");return;}
        ArrayList<String> need=new ArrayList<>();
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){need.add(Manifest.permission.ACCESS_COARSE_LOCATION);need.add(Manifest.permission.ACCESS_FINE_LOCATION);}
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)need.add(Manifest.permission.POST_NOTIFICATIONS);
        if(!need.isEmpty()){requestPermissions(need.toArray(new String[0]),1);return;}
        try{startForegroundService(new Intent(this,TrackingService.class));handler.postDelayed(()->{refreshFiles();updateStatus();},400);}catch(Exception e){message("Kunne ikke starte GPS-opptak: "+e.getMessage());}
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] grants){super.onRequestPermissionsResult(code,permissions,grants);if(code!=1)return;boolean ok=grants.length>0;for(int g:grants)ok&=g==PackageManager.PERMISSION_GRANTED;if(ok)startRecording();else message("Tillat nøyaktig posisjon og varsler for å starte opptaket. Du kan endre dette i Androids appinnstillinger.");}
    void updateStatus(){
        int battery=TrackingService.battery(this),start=getSharedPreferences("state",0).getInt("battery",-1);
        String speed=TrackingService.speed==null?"ukjent":String.format(Locale.forLanguageTag("nb"),"%.1f km/t",TrackingService.speed);
        String s=(TrackingService.active?"● Opptak på":"○ Opptak av")+"\n"+TrackingService.status+"\nFart: "+speed;
        if(TrackingService.active)s+=" · "+TrackingService.points+" punkter";
        s+="\nBatteri: "+battery+" %"+(TrackingService.active&&start>=0?" (ved start "+start+" %)":"");status.setText(s);
        if(!listed.equals(TrackingService.currentName)){listed=TrackingService.currentName;refreshFiles();}
    }
    String label(File f){try{long t=Long.parseLong(f.getName().replace("spor-","").replace(".csv",""));return new SimpleDateFormat("dd.MM.yyyy HH:mm:ss",Locale.forLanguageTag("nb")).format(new Date(t))+" · "+TrackStore.read(f).size()+" punkter";}catch(Exception e){return f.getName();}}
    void refreshFiles(){list.removeAllViews();File[] fs=TrackStore.files(this);if(selected==null&&fs.length>0)selected=fs[0];for(File f:fs){button(list,(f.equals(selected)?"✓ ":"")+label(f),v->{selected=f;refreshFiles();showSelected();});}if(fs.length==0)text(list,"Ingen spor ennå");}
    void showSelected(){if(selected==null)return;try{preview.rows=TrackStore.read(selected);preview.invalidate();}catch(IOException e){message("Kunne ikke lese sporet");}}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==2&&result==RESULT_OK&&data!=null&&data.getData()!=null&&exporting!=null){try(OutputStream out=getContentResolver().openOutputStream(data.getData())){if(out==null)throw new IOException();TrackStore.gpx(exporting,out);message("GPX lagret");}catch(IOException e){message("Kunne ikke eksportere GPX");}}exporting=null;}
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);if(selected!=null)b.putString("selected",selected.getName());if(exporting!=null)b.putString("exporting",exporting.getName());}
    @Override protected void onResume(){super.onResume();handler.post(tick);if(list!=null)refreshFiles();}
    @Override protected void onPause(){handler.removeCallbacks(tick);super.onPause();}
    static final class TrackView extends View {
        java.util.List<TrackStore.Row> rows=java.util.List.of();final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
        TrackView(Context c){super(c);setContentDescription("Forhåndsvisning av valgt spor; opphold tegnes som separate segmenter");}
        @Override protected void onDraw(Canvas c){super.onDraw(c);c.drawColor(Color.WHITE);pen.setColor(Color.rgb(21,94,239));pen.setStrokeWidth(5);
            if(rows.isEmpty()){pen.setTextSize(32);c.drawText("Ingen sporpunkter",24,55,pen);return;}
            double minX=Double.MAX_VALUE,maxX=-Double.MAX_VALUE,minY=Double.MAX_VALUE,maxY=-Double.MAX_VALUE,cos=Math.cos(Math.toRadians(rows.get(0).lat()));
            for(TrackStore.Row r:rows){double x=r.lon()*cos;minX=Math.min(minX,x);maxX=Math.max(maxX,x);minY=Math.min(minY,r.lat());maxY=Math.max(maxY,r.lat());}
            double scale=Math.min((getWidth()-48)/Math.max(.00001,maxX-minX),(getHeight()-48)/Math.max(.00001,maxY-minY));float px=0,py=0;int seg=-1;
            for(TrackStore.Row r:rows){float x=(float)(24+(r.lon()*cos-minX)*scale),y=(float)(getHeight()-24-(r.lat()-minY)*scale);if(seg==r.segment())c.drawLine(px,py,x,y,pen);else c.drawCircle(x,y,6,pen);seg=r.segment();px=x;py=y;}
        }
    }
}
