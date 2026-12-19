package no.apagg.potatrack;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

/** App-private diagnostic history. Only formatted events and scalar measurements enter the log. */
final class GpsLog {
    private static final ExecutorService writer=Executors.newSingleThreadExecutor();
    private static final int LIMIT=512*1024;
    private static final String CURRENT="gps-current.txt", PREVIOUS="gps-previous.txt";

    static void event(Context context,String message){
        File dir=context.getFilesDir();
        byte[] line=(Instant.now()+" "+message+"\n").getBytes(StandardCharsets.UTF_8);
        writer.execute(()->{
            try{
                File current=new File(dir,CURRENT);
                if(current.length()+line.length>LIMIT){
                    Files.move(current.toPath(),new File(dir,PREVIOUS).toPath(),StandardCopyOption.REPLACE_EXISTING);
                }
                try(FileOutputStream out=new FileOutputStream(current,true)){
                    out.write(line);
                }
            }catch(IOException | SecurityException error){
                android.util.Log.w("PotaGps","Kunne ikke skrive diagnoselogg");
            }
        });
    }

    static byte[] snapshot(File dir) throws IOException {
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        for(String name:new String[]{PREVIOUS,CURRENT}){
            File file=new File(dir,name);
            if(file.isFile())Files.copy(file.toPath(),bytes);
        }
        return bytes.toByteArray();
    }

    static void export(Context context,Uri uri){
        Context app=context.getApplicationContext();
        writer.execute(()->{
            try{
                byte[] data=snapshot(app.getFilesDir());
                if(data.length==0){
                    notifyUser(app,"Ingen GPS-hendelser å eksportere");
                    return;
                }
                try(OutputStream out=app.getContentResolver().openOutputStream(uri,"wt")){
                    if(out==null)throw new IOException();
                    out.write(data);
                }
                notifyUser(app,"Diagnoselogg lagret");
            }catch(IOException | RuntimeException error){
                notifyUser(app,"Kunne ikke eksportere diagnoseloggen");
            }
        });
    }

    private static void notifyUser(Context app,String message){
        new Handler(Looper.getMainLooper()).post(()->Toast.makeText(app,message,Toast.LENGTH_SHORT).show());
    }
}
