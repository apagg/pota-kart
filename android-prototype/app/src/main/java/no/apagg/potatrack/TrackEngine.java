package no.apagg.potatrack;

/** Pure recording policy. No Android/UI dependency; all units are metres/seconds. */
public final class TrackEngine {
    public static final double LIMIT = 10.0 / 3.6;
    public static final long GAP_MS = 30_000;
    public record Fix(double lat, double lon, long time, long elapsed, double accuracy, Double speed) {}
    public record Point(Fix fix, int segment, double speed) {}
    private Fix previous, accepted;
    private boolean broken = true;
    private int segment;
    public String status = "Venter på GPS";
    public Double speedKmh;
    public void pause(String reason) { broken = true; accepted = null; previous = null; speedKmh = null; status = reason; }
    public Point add(Fix f, long nowElapsed) {
        if (!Double.isFinite(f.lat) || !Double.isFinite(f.lon) || Math.abs(f.lat)>90 || Math.abs(f.lon)>180 || !Double.isFinite(f.accuracy) || f.accuracy<0 || f.accuracy>25 || f.elapsed>nowElapsed || nowElapsed-f.elapsed>15_000) { pause("Venter på nøyaktig GPS (maks 25 m)"); return null; }
        if (previous!=null && f.elapsed<=previous.elapsed) return null;
        Fix last=previous; previous=f;
        if (last!=null && f.elapsed-last.elapsed>GAP_MS) { broken=true; accepted=null; last=null; }
        double dt=last==null?0:(f.elapsed-last.elapsed)/1000.0;
        double derived=last==null?Double.NaN:distance(last,f)/dt;
        double speed=f.speed!=null && Double.isFinite(f.speed) && f.speed>=0?f.speed:derived;
        if (!Double.isFinite(speed)) { broken=true; status="Venter på fartsmåling"; speedKmh=null; return null; }
        speedKmh=speed*3.6;
        if (speed>=LIMIT || (last!=null && derived>LIMIT+(last.accuracy+f.accuracy)/dt)) { broken=true; accepted=null; status="Pause – fart 10 km/t eller mer / GPS-hopp"; return null; }
        status="Registrerer under 10 km/t";
        if (!broken && accepted!=null && distance(accepted,f)<3) return null; // Avoid stationary drift/duplicate points.
        if (broken) segment++;
        broken=false; accepted=f;
        return new Point(f,segment,speed);
    }
    public static double distance(Fix a, Fix b) {
        double dLat=Math.toRadians(b.lat-a.lat),dLon=Math.toRadians(b.lon-a.lon);
        double q=Math.sin(dLat/2)*Math.sin(dLat/2)+Math.cos(Math.toRadians(a.lat))*Math.cos(Math.toRadians(b.lat))*Math.sin(dLon/2)*Math.sin(dLon/2);
        return 6371000*2*Math.atan2(Math.sqrt(Math.min(1,q)),Math.sqrt(Math.max(0,1-q)));
    }
}
