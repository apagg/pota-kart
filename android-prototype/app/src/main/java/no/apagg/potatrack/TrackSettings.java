package no.apagg.potatrack;
import android.content.*;

final class TrackSettings {
    static final String PREFS="trackingOptions",ALL_SPEEDS="recordAllSpeeds",AUTO_STOP="autoStop",ROTATION="screenRotation";
    static SharedPreferences prefs(Context c){return c.getSharedPreferences(PREFS,0);}
    static boolean allSpeeds(Context c){return prefs(c).getBoolean(ALL_SPEEDS,false);}
    static boolean autoStop(Context c){return prefs(c).getBoolean(AUTO_STOP,true);}
    static boolean rotation(Context c){return prefs(c).getBoolean(ROTATION,false);}
    private TrackSettings(){}
}
