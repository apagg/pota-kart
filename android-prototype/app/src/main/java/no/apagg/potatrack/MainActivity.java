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
    MapPanel mapPanel;
    private ScrollView scroll;
    private FrameLayout content;
    private boolean mapShown;
    private Button mapTab,trackTab;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable tick=new Runnable(){public void run(){updateStatus();if(mapShown&&mapPanel!=null)mapPanel.render(selected,false);handler.postDelayed(this,1000);}};
    private String listed="";
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        getWindow().setStatusBarColor(Color.rgb(247,249,252));getWindow().setNavigationBarColor(Color.rgb(247,249,252));
        if(!TrackingService.active&&getSharedPreferences("state",0).getBoolean("interrupted",false)){TrackingService.status="Forrige opptak ble avbrutt. Lagrede punkter er bevart.";getSharedPreferences("state",0).edit().putBoolean("interrupted",false).apply();}
        if(b!=null){String exportName=b.getString("exporting");if(exportName!=null&&exportName.matches("spor-[0-9]+\\.csv"))exporting=new File(TrackStore.directory(this),exportName);String n=b.getString("selected");if(n!=null&&n.matches("spor-[0-9]+\\.csv"))selected=new File(TrackStore.directory(this),n);}
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(18),dp(12),dp(18),dp(12));root.setBackgroundColor(Color.rgb(247,249,252));
        scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.addView(root);
        LinearLayout host=new LinearLayout(this);host.setOrientation(LinearLayout.VERTICAL);host.setBackgroundColor(Color.rgb(247,249,252));
        host.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
        LinearLayout tabs=new LinearLayout(this);mapTab=new Button(this);mapTab.setText("Kart");mapTab.setAllCaps(false);mapTab.setMinHeight(dp(48));mapTab.setOnClickListener(v->showMap(false));trackTab=new Button(this);trackTab.setText("Spor");trackTab.setAllCaps(false);trackTab.setMinHeight(dp(48));trackTab.setOnClickListener(v->showTracks());
        tabs.addView(mapTab,new LinearLayout.LayoutParams(0,-2,1));tabs.addView(trackTab,new LinearLayout.LayoutParams(0,-2,1));host.addView(tabs);
        content=new FrameLayout(this);host.addView(content,new LinearLayout.LayoutParams(-1,0,1));mapPanel=new MapPanel(this);content.addView(mapPanel,new FrameLayout.LayoutParams(-1,-1));content.addView(scroll,new FrameLayout.LayoutParams(-1,-1));setContentView(host);
        TextView title=new TextView(this);title.setText("POTA Kart "+BuildConfig.VERSION_NAME);title.setTextSize(25);title.setTextColor(Color.rgb(20,50,82));root.addView(title);
        text(root,"Sporopptak under 10 km/t. Opptaket fortsetter med skjermen av og når du bytter til Kart.");
        status=text(root,"");status.setTextSize(17);status.setPadding(0,dp(16),0,dp(12));
        button(root,"Start nytt spor",v->startRecording());
        button(root,"Stopp og lagre",v->{startService(new Intent(this,TrackingService.class).setAction(TrackingService.STOP));handler.postDelayed(()->{refreshFiles();updateStatus();},300);});
        text(root,"Lagrede spor – velg et spor");list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);root.addView(list);
        preview=new TrackView(this);root.addView(preview,new LinearLayout.LayoutParams(-1,dp(230)));
        button(root,"Vis valgt spor på kartet",v->{showSelected();showMap(true);});
        button(root,"Eksporter valgt spor som GPX",v->{if(selected==null){message("Velg et spor først");return;}exporting=selected;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/gpx+xml").putExtra(Intent.EXTRA_TITLE,selected.getName().replace(".csv",".gpx"));startActivityForResult(i,2);});
        button(root,"Slett valgt spor",v->{if(selected==null)return;if(TrackingService.active&&selected.getName().equals(TrackingService.currentName)){message("Stopp opptaket før du sletter sporet");return;}File deleting=selected;new AlertDialog.Builder(this).setTitle("Slette valgt spor?").setMessage("Dette fjerner sporet fra denne telefonen.").setNegativeButton("Avbryt",null).setPositiveButton("Slett",(d,w)->{if(!deleting.delete())message("Kunne ikke slette sporet");else{selected=null;preview.rows=List.of();preview.invalidate();refreshFiles();}}).show();});
        text(root,"På kartet er pågående spor rødt og valgt lagret spor lilla. Parkdata følger appen; bakgrunnskart og ferske POTA-oppslag bruker nett.\n\nSporet lagres på telefonen. Avinstallering sletter lokale spor – eksporter dem først. Tvangsstopp og omstart av telefonen starter ikke opptak automatisk.");
        refreshFiles();showSelected();if(b==null||b.getBoolean("mapOpen",true))showMap(false);else showTracks();
    }
    void showMap(boolean fit){mapShown=true;scroll.setVisibility(View.GONE);mapPanel.setVisibility(View.VISIBLE);mapTab.setSelected(true);trackTab.setSelected(false);mapPanel.onResume();handler.postDelayed(()->{if(mapShown)mapPanel.render(selected,fit);},150);}
    void showTracks(){mapShown=false;mapPanel.setVisibility(View.GONE);scroll.setVisibility(View.VISIBLE);mapTab.setSelected(false);trackTab.setSelected(true);refreshFiles();updateStatus();}
    boolean tracksVisible(){return scroll.isShown()&&scroll.getHeight()>200&&scroll.getWindowVisibility()==View.VISIBLE;}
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
        try{startForegroundService(new Intent(this,TrackingService.class));handler.postDelayed(()->{if(TrackingService.active)selected=new File(TrackStore.directory(this),TrackingService.currentName);refreshFiles();updateStatus();},400);}catch(Exception e){message("Kunne ikke starte GPS-opptak: "+e.getMessage());}
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] grants){super.onRequestPermissionsResult(code,permissions,grants);if(code==2){mapPanel.replyLocationPermission();return;}if(code!=1)return;boolean ok=grants.length>0;for(int g:grants)ok&=g==PackageManager.PERMISSION_GRANTED;if(ok)startRecording();else message("Tillat nøyaktig posisjon og varsler for å starte opptaket. Du kan endre dette i Androids appinnstillinger.");}
    void updateStatus(){
        int battery=TrackingService.battery(this),start=getSharedPreferences("state",0).getInt("battery",-1);
        String speed=TrackingService.speed==null?"ukjent":String.format(Locale.forLanguageTag("nb"),"%.1f km/t",TrackingService.speed);
        String s=(TrackingService.active?"● Opptak på":"○ Opptak av")+"\n"+TrackingService.status+"\nFart: "+speed;
        if(TrackingService.active)s+=" · "+TrackingService.points+" punkter";
        s+="\nBatteri: "+battery+" %"+(TrackingService.active&&start>=0?" (ved start "+start+" %)":"");status.setText(s);trackTab.setText(TrackingService.active?"Spor ●":"Spor");
        if(!listed.equals(TrackingService.currentName)){listed=TrackingService.currentName;refreshFiles();}
    }
    String label(File f){try{long t=Long.parseLong(f.getName().replace("spor-","").replace(".csv",""));return new SimpleDateFormat("dd.MM.yyyy HH:mm:ss",Locale.forLanguageTag("nb")).format(new Date(t))+" · "+TrackStore.read(f).size()+" punkter";}catch(Exception e){return f.getName();}}
    void refreshFiles(){list.removeAllViews();File[] fs=TrackStore.files(this);if(selected==null&&fs.length>0)selected=fs[0];for(File f:fs){button(list,(f.equals(selected)?"✓ ":"")+label(f),v->{selected=f;refreshFiles();showSelected();});}if(fs.length==0)text(list,"Ingen spor ennå");}
    void showSelected(){if(selected==null)return;try{preview.rows=TrackStore.read(selected);preview.invalidate();if(mapShown)mapPanel.render(selected,false);}catch(IOException e){message("Kunne ikke lese sporet");}}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==2&&result==RESULT_OK&&data!=null&&data.getData()!=null&&exporting!=null){try(OutputStream out=getContentResolver().openOutputStream(data.getData())){if(out==null)throw new IOException();TrackStore.gpx(exporting,out);message("GPX lagret");}catch(IOException e){message("Kunne ikke eksportere GPX");}}exporting=null;}
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putBoolean("mapOpen",mapShown);if(selected!=null)b.putString("selected",selected.getName());if(exporting!=null)b.putString("exporting",exporting.getName());}
    @Override protected void onResume(){super.onResume();if(mapPanel!=null)mapPanel.onResume();handler.post(tick);if(list!=null)refreshFiles();}
    @Override protected void onPause(){handler.removeCallbacks(tick);if(mapPanel!=null)mapPanel.onPause();super.onPause();}
    @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);if(mapPanel!=null){content.removeView(mapPanel);mapPanel.destroy();}super.onDestroy();}
    @Override public void onBackPressed(){if(!mapShown){showMap(false);return;}super.onBackPressed();}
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
