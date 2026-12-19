package no.apagg.potatrack;

/** Separate from recording: driving must also keep GPS alive while its points are filtered. */
public final class GpsAutoStopPolicy {
    public static final long TIMEOUT_MS=30*60*1000L;
    public enum Reason { NO_SIGNAL,NO_MOVEMENT }
    private final TrackEngine observations=new TrackEngine(true);
    private long lastSignal,lastMovement;
    private TrackEngine.Fix anchor, candidate;
    long signalAge(long now){return now-lastSignal;}
    long movementAge(long now){return now-lastMovement;}
    public GpsAutoStopPolicy(long now){lastSignal=lastMovement=now;}
    public long deadline(){return Math.min(lastSignal,lastMovement)+TIMEOUT_MS;}
    public Reason reason(long now){if(now-lastSignal>=TIMEOUT_MS)return Reason.NO_SIGNAL;if(now-lastMovement>=TIMEOUT_MS)return Reason.NO_MOVEMENT;return null;}
    public void observe(TrackEngine.Fix fix,long now){
        observations.add(fix,now);
        if(!observations.usable){
            candidate=null;
            return;
        }
        lastSignal=Math.max(lastSignal,fix.elapsed());
        if(anchor==null){anchor=fix;return;}
        // Use one fixed anchor rather than adding little GPS errors into a fictitious walk.
        double threshold=Math.max(15,anchor.accuracy()+fix.accuracy());
        double distance=TrackEngine.distance(anchor,fix);
        if(distance<=threshold){
            candidate=null;
            return;
        }
        // Some devices report zero speed while walking. Require a second, independent
        // displacement away from the same anchor before trusting positions alone.
        if(observations.speedKmh==null || observations.speedKmh<.2*3.6){
            if(candidate==null || fix.elapsed()-candidate.elapsed()>60_000){
                candidate=fix;
                return;
            }
            double margin=Math.max(8,candidate.accuracy()+fix.accuracy());
            if(distance-TrackEngine.distance(anchor,candidate)<=margin)return;
        }
        lastMovement=Math.max(lastMovement,fix.elapsed());
        anchor=fix;
        candidate=null;
    }
}
