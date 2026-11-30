package no.apagg.potatrack;
import org.junit.Test;
import static org.junit.Assert.*;
public class TrackEngineTest {
    TrackEngine.Fix f(double lon,long t,Double speed,double accuracy){return new TrackEngine.Fix(59,lon,1700000000000L+t,t,accuracy,speed);}
    @Test public void thresholdAndSegments(){TrackEngine e=new TrackEngine();assertNotNull(e.add(f(11,1000,1.0,3),1000));assertNotNull(e.add(f(11.0001,6000,1.0,3),6000));assertNotNull(e.add(f(11.0002,11000,10.0/3.6,3),11000));assertNull(e.add(f(11.0003,16000,10.01/3.6,3),16000));assertEquals(2,e.add(f(11.0004,21000,1.0,3),21000).segment());}
    @Test public void staleAccuracyGapsAndJumps(){TrackEngine e=new TrackEngine();assertNull(e.add(f(11,1000,1.0,3),20000));assertNull(e.add(f(11,21000,1.0,50),21000));assertEquals(1,e.add(f(11,22000,1.0,3),22000).segment());assertNull(e.add(f(12,25000,1.0,3),25000));assertEquals(2,e.add(f(12.0001,30000,1.0,3),30000).segment());assertEquals(3,e.add(f(12.0002,70000,1.0,3),70000).segment());}
    @Test public void missingSpeedAndStationary(){TrackEngine e=new TrackEngine();assertNull(e.add(f(11,1000,null,3),1000));assertNotNull(e.add(f(11.0001,6000,null,3),6000));assertNull(e.add(f(11.0001,11000,0.0,3),11000));e.pause("GPS av");assertNull(e.add(f(11.0002,16000,null,3),16000));assertEquals(2,e.add(f(11.0003,21000,null,3),21000).segment());}
    @Test public void invalidAndOutOfOrder(){TrackEngine e=new TrackEngine();assertNull(e.add(f(Double.NaN,1000,1.0,3),1000));assertNotNull(e.add(f(11,2000,1.0,3),2000));assertNull(e.add(f(11,1000,1.0,3),2000));assertNull(e.add(f(11,3000,Double.NaN,3),20000));}
}
