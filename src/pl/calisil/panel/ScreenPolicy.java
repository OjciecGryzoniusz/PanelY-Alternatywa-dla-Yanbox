package pl.calisil.panel;

import android.content.*;
import android.provider.Settings;
import android.view.WindowManager;
import android.widget.Toast;
import java.util.Calendar;
import static android.provider.Settings.System.*;

/** Save just the settings we change. Restore on normal end, service restart or next app launch. */
final class ScreenPolicy {
    static final String[] LIGHT={"Bez zmian","Jasność adaptacyjna","Dzień i noc według godzin"};
    static final String[] ROTATION={"Bez zmian","Włącz autoobrót","Zablokuj bieżącą orientację"};
    private static final String OLD="display.old.";
    private static final String[] KEYS={SCREEN_BRIGHTNESS,SCREEN_BRIGHTNESS_MODE,USER_ROTATION,ACCELEROMETER_ROTATION};
    private static BroadcastReceiver clock;
    private static Context active;
    private static int lastLevel=-1;
    static int light(Context c) { return DriveRules.limit(Palette.prefs(c).getInt("light",0),0,2); }
    static int rotate(Context c) { return DriveRules.limit(Palette.prefs(c).getInt("rotation",0),0,2); }
    static int time(Context c,boolean day) { return Palette.prefs(c).getInt(day?"day.begin":"night.begin",day?420:1200); }
    static int percent(Context c,boolean day) { return Palette.prefs(c).getInt(day?"day.light":"night.light",day?75:20); }
    static boolean allowed(Context c) { return Settings.System.canWrite(c); }
    static boolean configured(Context c) { return light(c)!=0 || rotate(c)!=0; }
    static boolean pending(Context c) {
        for (String key:KEYS) if(Palette.prefs(c).contains(OLD+key)) return true;
        return false;
    }
    // Changing the mode may change its companion value immediately. Capture both first.
    private static boolean save(Context c) {
        SharedPreferences p=Palette.prefs(c);
        SharedPreferences.Editor snapshot=p.edit();
        try {
            for(String key:KEYS) {
                boolean brightness=SCREEN_BRIGHTNESS.equals(key) || SCREEN_BRIGHTNESS_MODE.equals(key);
                if((brightness?light(c):rotate(c))==0 || p.contains(OLD+key)) continue;
                int before=USER_ROTATION.equals(key)?getInt(c.getContentResolver(),key,0):getInt(c.getContentResolver(),key);
                snapshot.putInt(OLD+key,before);
            }
            return snapshot.commit();
        } catch(RuntimeException | Settings.SettingNotFoundException e) {return false;}
    }
    private static boolean write(Context c,String key,int value) {
        try {
            int before=getInt(c.getContentResolver(),key,-1);
            return before==value || putInt(c.getContentResolver(),key,value);
        } catch (RuntimeException e) {return false;}
    }
    static void recover(Context c) {
        if(active!=null || !pending(c) || !allowed(c)) return;
        SharedPreferences p=Palette.prefs(c);
        SharedPreferences.Editor done=p.edit();
        for(String key:KEYS) {
            if (!p.contains(OLD+key)) continue;
            if(write(c,key,p.getInt(OLD+key,0))) done.remove(OLD+key);
        }
        done.commit();
    }
    static void end(Context c) {
        if(clock!=null && active!=null) {
            try { active.unregisterReceiver(clock); } catch(RuntimeException ignored) {}
        }
        active=null; clock=null; lastLevel=-1;
        recover(c);
    }
    static void applyChanges(Context c) {
        if(Link.state==Link.ON && !Link.pending()) { end(c);start(c); }
        else if(Link.state==Link.OFF) recover(c);
    }
    private static boolean updateClock(Context c) {
        Calendar t=Calendar.getInstance();
        boolean day=DriveRules.day(t.get(Calendar.HOUR_OF_DAY)*60+t.get(Calendar.MINUTE),time(c,true),time(c,false));
        int value=DriveRules.level(percent(c,day));
        if(value==lastLevel) return true;
        if(!write(c,SCREEN_BRIGHTNESS,value)) return false;
        lastLevel=value;
        return true;
    }
    static void start(Context context) {
        if (active!=null || !configured(context)) return;
        Context c=context.getApplicationContext();
        if (!allowed(c)) {
            Toast.makeText(c,"Brak zgody na zmianę ekranu. Tryb AA nadal działa.",Toast.LENGTH_LONG).show();
            return;
        }
        recover(c);
        if(pending(c) || !save(c)) {
            Toast.makeText(c,"Sprawdź uprawnienia ekranu. Nie udało się zapisać ustawień.",Toast.LENGTH_LONG).show();
            return;
        }
        active=c;
        boolean ok=true;
        if(rotate(c)==1) ok=write(c,ACCELEROMETER_ROTATION,1);
        if(rotate(c)==2) {
            int rot=c.getSystemService(WindowManager.class).getDefaultDisplay().getRotation();
            ok=write(c,USER_ROTATION,rot) && write(c,ACCELEROMETER_ROTATION,0);
        }
        if(light(c)==1) ok=write(c,SCREEN_BRIGHTNESS_MODE,SCREEN_BRIGHTNESS_MODE_AUTOMATIC) && ok;
        if(light(c)==2) {
            ok=write(c,SCREEN_BRIGHTNESS_MODE,SCREEN_BRIGHTNESS_MODE_MANUAL) && updateClock(c) && ok;
            if(ok) {
                clock=new BroadcastReceiver() {
                    @Override public void onReceive(Context app,Intent intent) {
                        if (active!=null && light(active)==2 && allowed(active)) updateClock(active);
                    }
                };
                IntentFilter f=new IntentFilter(Intent.ACTION_TIME_TICK);
                f.addAction(Intent.ACTION_TIME_CHANGED);
                f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
                f.addAction(Intent.ACTION_SCREEN_ON);
                try { c.registerReceiver(clock,f); } catch(RuntimeException problem) { ok=false; }
            }
        }
        if(!ok) {
            end(c);
            Toast.makeText(c,"Nie udało się zastosować ustawień ekranu. Sprawdź uprawnienia.",Toast.LENGTH_LONG).show();
        }
    }
}
