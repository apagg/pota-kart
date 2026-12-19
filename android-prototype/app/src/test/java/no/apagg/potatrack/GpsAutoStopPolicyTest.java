package no.apagg.potatrack;
import org.junit.Test;
import static org.junit.Assert.*;

public class GpsAutoStopPolicyTest {
    @Test public void twoHourWalkWithIncorrectSpeedContinuesUntilRealStop(){
        for(double speed:new double[]{0,.1,1.25}){
            GpsAutoStopPolicy policy=new GpsAutoStopPolicy(0);
            for(long t=0;t<=7_200_000;t+=3000){
                assertNull(policy.reason(t));
                policy.observe(f(11+t/50_000_000.0,t,speed,4),t);
            }
            long stop=policy.deadline();
            assertTrue(stop>8_940_000);
            for(long t=7_203_000;t<stop;t+=3000)policy.observe(f(11.144,t,0,4),t);
            assertEquals(GpsAutoStopPolicy.Reason.NO_MOVEMENT,policy.reason(stop));
        }
    }
    @Test public void isolatedOffsetAndReturnCannotConfirmWalking(){
        GpsAutoStopPolicy policy=new GpsAutoStopPolicy(0);
        for(long t=0;t<=1_800_000;t+=15000){
            policy.observe(f(t%60000==15000?11.0004:11,t,0,4),t);
        }
        assertEquals(GpsAutoStopPolicy.Reason.NO_MOVEMENT,policy.reason(1_800_000));
    }
    TrackEngine.Fix f(double lon,long t,double speed,double accuracy){return new TrackEngine.Fix(59,lon,1700000000000L+t,t,accuracy,speed);}
    @Test public void noSignalExpiresAtThirtyMinutesNotBefore(){
        GpsAutoStopPolicy p=new GpsAutoStopPolicy(1000);assertEquals(1_800_000,GpsAutoStopPolicy.TIMEOUT_MS);
        assertNull(p.reason(1_800_999));assertEquals(GpsAutoStopPolicy.Reason.NO_SIGNAL,p.reason(1_801_000));
    }
    @Test public void stationarySignalAndSmallDriftDoNotResetMovement(){
        GpsAutoStopPolicy p=new GpsAutoStopPolicy(0);
        for(int i=0;i<=72;i++){long t=i*25000L;p.observe(f(11+Math.sin(i)*.00005,t,1,3),t);}
        assertEquals(GpsAutoStopPolicy.Reason.NO_MOVEMENT,p.reason(1_800_000));
    }
    @Test public void drivingKeepsGpsAliveEvenWhenRecordingIsPaused(){
        GpsAutoStopPolicy p=new GpsAutoStopPolicy(0);RecordingPolicy recording=new RecordingPolicy();
        for(int i=0;i<=40;i++){long t=i*60000L;TrackEngine.Fix fix=f(11+i*.004,t,8,3);p.observe(fix,t);assertTrue(recording.add(fix,t).isEmpty());assertNull(p.reason(t));}
        assertTrue(p.deadline()>2_400_000);
    }
    @Test public void poorAndStaleFixesDoNotKeepSignalAlive(){
        GpsAutoStopPolicy p=new GpsAutoStopPolicy(0);p.observe(f(11,1000,1,3),1000);
        p.observe(f(11.01,1_700_000,1,80),1_700_000);
        p.observe(f(11.01,1000,1,3),1_800_000);
        assertNull(p.reason(1_799_999));assertEquals(GpsAutoStopPolicy.Reason.NO_MOVEMENT,p.reason(1_800_000));
        assertEquals(GpsAutoStopPolicy.Reason.NO_SIGNAL,p.reason(1_801_000));
    }
    @Test public void gpsHopAndReportedStationaryDriftAreNotMovement(){
        GpsAutoStopPolicy p=new GpsAutoStopPolicy(0);p.observe(f(11,1000,1,3),1000);
        p.observe(f(12,4000,1,3),4000);assertEquals(1_800_000,p.deadline());
        p.observe(f(12.0001,7000,0,3),7000);assertEquals(1_800_000,p.deadline());
    }
}
