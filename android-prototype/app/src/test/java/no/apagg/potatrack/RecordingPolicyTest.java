package no.apagg.potatrack;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class RecordingPolicyTest {
    TrackEngine.Fix f(double lon,long t,double speed,double accuracy){return new TrackEngine.Fix(59,lon,1700000000000L+t,t,accuracy,speed);}
    List<TrackEngine.Point> add(RecordingPolicy p,double lon,long t,double speed){return p.add(f(lon,t,speed,3),t);}
    @Test public void ordinaryWalkingStartsImmediatelyAndTenIsAllowed(){
        RecordingPolicy p=new RecordingPolicy();assertEquals(1,add(p,11,1000,1).size());
        assertEquals(1,add(p,11.0001,6000,10.0/3.6).size());assertFalse(p.waitingAfterDriving());
        assertTrue(add(p,11.0002,11000,10.01/3.6).isEmpty());assertTrue(p.waitingAfterDriving());
    }
    @Test public void trafficLightsAndLongStationaryDriftNeverCommit(){
        RecordingPolicy p=new RecordingPolicy();add(p,11,1000,8);
        for(int i=1;i<=40;i++)assertTrue(add(p,11+i*.00002,1000+i*5000,0).isEmpty());
        assertTrue(p.waitingAfterDriving());
        for(int i=0;i<12;i++)assertTrue(add(p,11.0008+i*.0001,206000+i*5000,1).isEmpty());
        assertTrue(add(p,11.002,266000,8).isEmpty());
        assertTrue(add(p,11.002,271000,0).isEmpty());
        assertTrue(p.waitingAfterDriving());
    }
    @Test public void ninetySecondsReleasesTheWholeWalkWithNoDrivingConnection(){
        RecordingPolicy p=new RecordingPolicy();assertEquals(1,add(p,11,1000,1).get(0).segment());add(p,11.0001,6000,8);
        for(int i=0;i<18;i++)assertTrue(add(p,11.0002+i*.0001,11000+i*5000,1).isEmpty());
        List<TrackEngine.Point> points=add(p,11.002,101000,1);
        assertEquals(19,points.size());assertEquals(11000,points.get(0).fix().elapsed());assertEquals(101000,points.get(18).fix().elapsed());
        assertTrue(points.stream().allMatch(x->x.segment()==2));assertFalse(p.waitingAfterDriving());
        assertEquals(1,add(p,11.0021,106000,1).size());
    }
    @Test public void resumedDrivingDiscardsCandidatesAndRestartsClock(){
        RecordingPolicy p=new RecordingPolicy(true);
        for(int i=0;i<17;i++)assertTrue(add(p,11+i*.0001,1000+i*5000,1).isEmpty());
        add(p,11.0017,86000,8);
        for(int i=0;i<18;i++)assertTrue(add(p,11.0018+i*.0001,91000+i*5000,1).isEmpty());
        var points=add(p,11.0036,181000,1);assertEquals(19,points.size());assertEquals(91000,points.get(0).fix().elapsed());
    }
    @Test public void qualityLossGpsPauseAndLongIdleDiscardUnconfirmedPoints(){
        RecordingPolicy p=new RecordingPolicy(true);
        for(int i=0;i<10;i++)add(p,11+i*.0001,1000+i*5000,1);
        p.add(f(11.001,51000,1,50),51000);assertTrue(p.waitingAfterDriving());
        for(int i=0;i<8;i++)assertTrue(add(p,11.0011+i*.0001,56000+i*5000,1).isEmpty());
        p.pause("GPS av");assertTrue(p.waitingAfterDriving());
        add(p,11.002,96000,1);
        for(int i=1;i<=5;i++)assertTrue(add(p,11.002,96000+i*5000,0).isEmpty());
        for(int i=0;i<18;i++)assertTrue(add(p,11.0021+i*.0001,126000+i*5000,1).isEmpty());
        var points=add(p,11.0039,216000,1);assertEquals(126000,points.get(0).fix().elapsed());
    }
    @Test public void timeAloneIsInsufficientWithoutFiftyMetres(){
        RecordingPolicy p=new RecordingPolicy(true);
        for(int i=0;i<=14;i++)assertTrue(add(p,11+i*.00006,1000+i*15000,.5).isEmpty());
        var points=add(p,11.0009,226000,.5);assertEquals(16,points.size());assertFalse(p.waitingAfterDriving());
    }
    @Test public void poorFixesDoNotInventDrivingAndAHopAloneKeepsNormalRecovery(){
        RecordingPolicy p=new RecordingPolicy();assertTrue(p.add(f(11,1000,8,50),1000).isEmpty());assertFalse(p.waitingAfterDriving());
        assertEquals(1,add(p,11,6000,1).size());assertTrue(add(p,12,11000,1).isEmpty());assertFalse(p.waitingAfterDriving());
        assertEquals(1,add(p,12.0001,16000,1).size());
    }
    @Test public void actualDrivingWithFastCoordinateMovementLatchesThePause(){
        RecordingPolicy p=new RecordingPolicy();add(p,11,1000,1);
        assertTrue(add(p,11.0005,4000,9).isEmpty());assertTrue(p.waitingAfterDriving());
        assertTrue(add(p,11.0005,7000,0).isEmpty());
    }
    @Test public void allSpeedsRecordDrivingImmediatelyButStillRejectBadGps(){
        RecordingPolicy p=new RecordingPolicy(true,true);assertEquals(1,add(p,11,1000,8).size());
        assertEquals(1,add(p,11.0005,4000,8).size());assertFalse(p.waitingAfterDriving());
        assertTrue(p.add(f(11.001,7000,8,80),7000).isEmpty());
        add(p,11.001,10000,1);assertTrue(add(p,12,13000,1).isEmpty());
    }
    @Test public void changingSpeedOptionDiscardsBufferAndBreaksSegments(){
        RecordingPolicy p=new RecordingPolicy(true);assertTrue(add(p,11,1000,1).isEmpty());
        p.setRecordAllSpeeds(true);var all=add(p,11.0005,4000,8);assertEquals(1,all.size());assertEquals(2,all.get(0).segment());
        p.setRecordAllSpeeds(false);var walking=add(p,11.0006,7000,1);assertEquals(3,walking.get(0).segment());
        assertTrue(add(p,11.001,10000,8).isEmpty());assertTrue(p.waitingAfterDriving());
    }

}
