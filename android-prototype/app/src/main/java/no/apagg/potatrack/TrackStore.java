package no.apagg.potatrack;

import android.content.Context;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;

public final class TrackStore {
    public static File directory(Context c) { File d=new File(c.getFilesDir(),"tracks"); if(!d.exists()&&!d.mkdirs())throw new IllegalStateException("Kunne ikke opprette sporlager"); return d; }
    public static File create(Context c) throws IOException { File f=new File(directory(c),"spor-"+System.currentTimeMillis()+".csv");if(!f.createNewFile())throw new IOException("Sporet finnes allerede");return f; }
    public static File[] files(Context c) { File[] fs=directory(c).listFiles((d,n)->n.matches("spor-[0-9]+\\.csv"));if(fs==null)return new File[0];Arrays.sort(fs,Comparator.comparing(File::getName).reversed());return fs; }
    public static void append(File file, TrackEngine.Point point) throws IOException { appendAll(file,List.of(point)); }
    public static synchronized void appendAll(File file,List<TrackEngine.Point> points) throws IOException {
        if(points.isEmpty())return;
        try(FileOutputStream out=new FileOutputStream(file,true)){
            for(TrackEngine.Point point:points){
                TrackEngine.Fix f=point.fix();String row=f.lat()+","+f.lon()+","+f.time()+","+point.segment()+","+f.accuracy()+","+point.speed()+"\n";
                out.write(row.getBytes(StandardCharsets.UTF_8));
            }
            out.getFD().sync();
        }
    }
    public record Row(double lat,double lon,long time,int segment) {}
    public static synchronized List<Row> read(File f) throws IOException {
        List<Row> out=new ArrayList<>();try(BufferedReader in=new BufferedReader(new InputStreamReader(new FileInputStream(f),StandardCharsets.UTF_8))){String s;while((s=in.readLine())!=null){String[] a=s.split(",");try{if(a.length==6)out.add(new Row(Double.parseDouble(a[0]),Double.parseDouble(a[1]),Long.parseLong(a[2]),Integer.parseInt(a[3])));}catch(NumberFormatException ignored){/* A truncated final write never destroys earlier points. */}}}return out;
    }
    public static void gpx(File file,OutputStream output) throws IOException {
        Writer w=new OutputStreamWriter(output,StandardCharsets.UTF_8);w.write("<?xml version=\"1.0\" encoding=\"UTF-8\"?><gpx version=\"1.1\" creator=\"POTA Spor\" xmlns=\"http://www.topografix.com/GPX/1/1\"><trk><name>POTA-spor</name>");
        int segment=-1;for(Row p:read(file)){if(p.segment!=segment){if(segment!=-1)w.write("</trkseg>");w.write("<trkseg>");segment=p.segment;}w.write("<trkpt lat=\""+p.lat+"\" lon=\""+p.lon+"\"><time>"+Instant.ofEpochMilli(p.time)+"</time></trkpt>");}
        if(segment!=-1)w.write("</trkseg>");w.write("</trk></gpx>");w.flush();
    }
}
