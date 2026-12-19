package no.apagg.potatrack;

import java.util.*;

/** After driving, confirm a walking period before committing its buffered points. */
public final class RecordingPolicy {
    public static final long CONFIRM_MS=90_000,MAX_IDLE_MS=15_000;
    public static final double MIN_MOVEMENT=50,MIN_WALK_SPEED=.5;
    private final TrackEngine filter;
    private boolean recordAllSpeeds;
    private final List<TrackEngine.Point> pending=new ArrayList<>();
    private boolean afterDriving;
    private long started=-1,lastMoving=-1;
    private double movement;
    public String status="Venter på GPS";
    public Double speedKmh;
    public RecordingPolicy(){this(false);}
    public RecordingPolicy(boolean afterDriving){this(afterDriving,false);}
    public RecordingPolicy(boolean afterDriving,boolean recordAllSpeeds){this.recordAllSpeeds=recordAllSpeeds;filter=new TrackEngine(recordAllSpeeds);this.afterDriving=afterDriving&&!recordAllSpeeds;}
    public void setRecordAllSpeeds(boolean enabled){
        if(recordAllSpeeds==enabled)return;
        recordAllSpeeds=enabled;clearPending();filter.setAllowHighSpeed(enabled);
        if(enabled)afterDriving=false;
    }
    int pendingCount(){return pending.size();}
    String measurementReason(){
        if(!filter.usable && filter.status.startsWith("Registrerer"))return "gammelt eller duplisert tidspunkt";
        if(!filter.status.startsWith("Registrerer"))return filter.status;
        return afterDriving?"venter på bekreftet gange":"under 3 m fra forrige punkt";
    }
    public boolean waitingAfterDriving(){return afterDriving;}
    private void clearPending(){pending.clear();started=-1;lastMoving=-1;movement=0;}
    public void pause(String reason){filter.pause(reason);clearPending();status=reason;speedKmh=null;}
    public List<TrackEngine.Point> add(TrackEngine.Fix fix,long now){
        TrackEngine.Point point=filter.add(fix,now);status=filter.status;speedKmh=filter.speedKmh;
        if(recordAllSpeeds){if(status.startsWith("Registrerer"))status="Registrerer alle hastigheter";return point==null?List.of():List.of(point);}
        // Only a valid high-speed fix latches driving. A rejected GPS hop alone does not.
        if(filter.usable&&status.startsWith("Pause")&&speedKmh!=null&&speedKmh>10){afterDriving=true;clearPending();return List.of();}
        if(!afterDriving)return point==null?List.of():List.of(point);
        if(!status.startsWith("Registrerer")){clearPending();return List.of();}
        if(lastMoving>=0&&fix.elapsed()-lastMoving>MAX_IDLE_MS)clearPending();
        if(point!=null&&point.speed()>=MIN_WALK_SPEED){
            if(!pending.isEmpty()&&pending.get(pending.size()-1).segment()!=point.segment())clearPending();
            if(started<0)started=fix.elapsed();
            if(!pending.isEmpty())movement+=TrackEngine.distance(pending.get(pending.size()-1).fix(),fix);
            pending.add(point);lastMoving=fix.elapsed();
            if(fix.elapsed()-started>=CONFIRM_MS&&movement>=MIN_MOVEMENT){
                List<TrackEngine.Point> confirmed=new ArrayList<>(pending);clearPending();afterDriving=false;
                status="Registrerer opptil 10 km/t";return confirmed;
            }
        }
        status=started<0?"Pause etter kjøring – venter på bevegelse":"Pause etter kjøring – bekrefter gange "+Math.min(90,(fix.elapsed()-started)/1000)+"/90 s · "+Math.round(movement)+"/50 m";
        return List.of();
    }
}
