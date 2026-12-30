package pl.calisil.panel;

import android.app.*;
import android.content.*;
import android.os.*;
import android.provider.Settings;

/** Event-driven. Keep the receiver registered only while the driver opts into power control. */
public final class PowerWatch extends Service {
    private static final String ENABLED="power.enabled", APPROVED="power.version",
        CHANNEL="power", DISABLE="pl.calisil.panel.DISABLE_POWER";
    private static final int NOTICE=23;
    private static PowerWatch service;
    private boolean registered,connected,waiting,announced,cable,radioOn;
    private Radio radio;
    private int rule;
    private long stopAt;
    static int mode(Context c) { return DriveRules.limit(Palette.prefs(c).getInt("rule",0),0,2); }
    static String device(Context c) { return Palette.prefs(c).getString("radio.address",""); }
    static int delay(Context c) { return DriveRules.limit(Palette.prefs(c).getInt("grace",2),0,120); }
    static String description(Context c) { return DriveRules.MODES[mode(c)]; }
    static boolean activeCondition(Context c) {
        if(!enabled(c)) return true;
        if(!running()) return false;
        return DriveRules.matches(service.rule,plugged(c),service.radioOn && Radio.allowed(c));
    }
    static boolean canForceStop() {
        return running() && enabled(service) && !service.connected && !activeCondition(service)
            && (Link.state==Link.CLOSING || Link.state==Link.OFF);
    }
    static void reload(Context c) {
        if (!enabled(c)) return;
        if (running()) {
            try { service.setup(); Link.refresh(); }
            catch(RuntimeException e) { disable(c); }
        } else restore(c);
    }
    static String status(Context c) {
        if (!enabled(c)) return "Automatyka jest wyłączona.";
        if (!running()) return "Uruchamiam nasłuch…";
        if (!permitted(c)) return "Brak zgody na start z tła.";
        if (mode(c)!=0 && !Radio.allowed(c)) return "Przyznaj dostęp do Bluetooth.";
        if (mode(c)!=0 && !Radio.on(c)) return "Włącz Bluetooth w telefonie.";
        if (service.stopAt>0) return "Czekam na ponowne połączenie.";
        if (Link.fromPower()) return "Trwa sesja automatyczna.";
        if (Link.state!=Link.OFF) return "Sesja ręczna pozostanie aktywna.";
        return service.waiting?"Czekam na uruchomienie.":service.idleMessage();
    }
    private String idleMessage() {
        if (connected) return "Start przy kolejnym podłączeniu.";
        if (rule==DriveRules.CABLE) return "Czekam na podłączenie ładowarki.";
        if (rule==DriveRules.BOTH && !cable && !radioOn) return "Czekam na ładowarkę i Bluetooth.";
        return radioOn ? "Czekam na ładowarkę." : "Czekam na połączenie Bluetooth.";
    }
    private String lastMessage;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final Runnable observer=this::sessionChanged;

    static boolean enabled(Context c) { return Palette.prefs(c).getBoolean(ENABLED,false); }
    static boolean running() { return service!=null && service.registered; }
    static boolean permitted(Context c) {
        return Build.VERSION.SDK_INT<29 || Settings.canDrawOverlays(c);
    }
    static boolean unlocked(Context c) {
        return c.getSystemService(PowerManager.class).isInteractive()
            && !c.getSystemService(KeyguardManager.class).isKeyguardLocked();
    }
    private static boolean isPlugged(Intent battery) {
        return battery!=null && battery.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0;
    }
    static boolean plugged(Context c) {
        return isPlugged(c.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED)));
    }
    static boolean approved(Context c,Target t) {
        if (t.error!=null || t.version==null) return false;
        SharedPreferences p=Palette.prefs(c);
        return t.version.equals(p.getString(APPROVED,"")) || t.version.equals(p.getString("accepted",""));
    }
    static boolean canStart(Context c) {
        return enabled(c) && running() && service.waiting && service.connected && activeCondition(c) && unlocked(c);
    }
    static boolean enable(Context c,String version) {
        Palette.prefs(c).edit().putBoolean(ENABLED,true).putString(APPROVED,version).apply();
        try { c.startForegroundService(new Intent(c,PowerWatch.class)); return true; }
        catch (RuntimeException ex) { disable(c); return false; }
    }
    static void disable(Context c) {
        Palette.prefs(c).edit().remove(ENABLED).remove(APPROVED).apply();
        if (service!=null) { service.cancelPending();service.cancelStop(); }
        StopBridge.cancel();
        c.stopService(new Intent(c,PowerWatch.class));
    }
    static void claimed() {
        if (service!=null) {
            service.cancelPending();
            service.sessionChanged();
        }
    }
    static void restore(Context c) {
        if (enabled(c) && !running()) {
            try { c.startForegroundService(new Intent(c,PowerWatch.class).setAction("RESTORE")); }
            catch (RuntimeException ignored) { /* Offer restart from settings on next visit. */ }
        }
    }
    public static final class Restart extends BroadcastReceiver {
        @Override public void onReceive(Context c,Intent i) {
            if(Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())&&ObdService.option(c,"serviceAuto")&&ObdService.option(c,"background"))ObdService.start(c,false);
            if (Link.state==Link.OFF) ScreenPolicy.recover(c);
            if (Intent.ACTION_BOOT_COMPLETED.equals(i.getAction()) ||
                    Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction())) restore(c);
        }
    }
    private void cancelStop() { stopAt=0;ui.removeCallbacks(detach); }
    private final Runnable detach=()->{
        stopAt=0;
        if (!DriveRules.autoEnd(Link.fromPower(),enabled(this),connected || activeCondition(this))) return;
        boolean stop=Link.state==Link.ON && !Link.pending() && StopBridge.enabled(this);
        Link.end();
        if (stop) StopBridge.endTrip(this);
        sessionChanged();
    };
    private final Runnable checkLaunch=()->{
        if (waiting && connected && Link.state==Link.OFF) {
            announced=false;
            post("Dotknij, aby otworzyć widok AA.",true);
        }
    };
    private final Runnable attach=this::attempt;
    private final BroadcastReceiver receiver=new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (!enabled(c)) return;
            String a=i.getAction();
            if (Intent.ACTION_BATTERY_CHANGED.equals(a)) power(isPlugged(i));
            else if (Intent.ACTION_POWER_CONNECTED.equals(a)) power(true);
            else if (Intent.ACTION_POWER_DISCONNECTED.equals(a)) power(false);
            else if (waiting && connected && !announced) {
                ui.removeCallbacks(attach);
                ui.postDelayed(attach,450);
            }
        }
    };
    private void setup() {
        ui.removeCallbacks(checkLaunch); cancelPending(); cancelStop(); StopBridge.cancel();
        if (radio!=null) { radio.close();radio=null; }
        rule=mode(this);
        cable=plugged(this);radioOn=false;
        connected=DriveRules.matches(rule,cable,false);
        if (rule!=DriveRules.CABLE && !device(this).isEmpty()) {
            radio=new Radio(this,device(this),value->{
                if (radioOn==value || !enabled(this)) return;
                radioOn=value; edge();
            });
            radio.register();
        }
        sessionChanged();
    }
    private void power(boolean value) {
        if (cable==value) return;
        cable=value;
        if(rule!=DriveRules.RADIO) edge();
    }
    private void edge() {
        boolean now=DriveRules.matches(rule,cable,radioOn && Radio.allowed(this));
        if (connected==now) { sessionChanged(); return; }
        connected=now;
        cancelStop(); cancelPending();
        if (!now) {
            if (Link.fromPower() && Link.state!=Link.CLOSING) {
                if (Link.state==Link.ON && !Link.pending()) {
                    int wait=delay(this);
                    stopAt=SystemClock.elapsedRealtime()+wait*1000L;
                    ui.postDelayed(detach,wait*1000L);
                } else Link.end();
            }
        } else {
            StopBridge.cancel();
            if (Link.state==Link.OFF || Link.state==Link.CLOSING) waiting=true;
        }
        Link.refresh();
    }
    private void cancelPending() {
        waiting=false;
        announced=false;
        ui.removeCallbacks(attach);
        ui.removeCallbacks(checkLaunch);
    }
    private void attempt() {
        if (!enabled(this) || !waiting || !connected || !activeCondition(this) || announced) return;
        if (Link.state==Link.CLOSING) return; // the observer retries once OFF
        if (Link.state!=Link.OFF) { cancelPending(); sessionChanged(); return; }
        if (!unlocked(this)) { post("Odblokuj telefon, aby włączyć widok AA.",false); return; }
        Target t=new Target(this);
        if (!approved(this,t)) {
            post("Otwórz Panel Y i potwierdź wersję Yanosika.",false);
            return;
        }
        if (!permitted(this)) {
            post("Dotknij, aby włączyć widok AA. Brak zgody na automatyczny start.",true);
            return;
        }
        announced=true;
        post("Uruchamiam widok AA…",true);
        try { startActivity(SwitchPanel.intent(this,SwitchPanel.POWER)); }
        catch (RuntimeException ignored) { /* A tap on the notification can still start it. */ }
        ui.postDelayed(checkLaunch,5500);
    }
    private void sessionChanged() {
        if (!registered || !enabled(this)) return;
        if (Link.state!=Link.ON) cancelStop();
        if (Link.state!=Link.OFF && Link.state!=Link.CLOSING) {
            cancelPending();
            if (stopAt>0) post("Rozłączę za "+delay(this)+" s, jeśli połączenie nie wróci.",false);
            else post(Link.fromPower()?"Sterowanie automatyczne · "+description(this):"Sesja ręczna pozostanie aktywna.",false);
        } else if (waiting && connected && Link.state==Link.OFF && !announced) {
            ui.removeCallbacks(attach);
            ui.postDelayed(attach,1200);
        } else if (!waiting) post(idleMessage(),false);
    }
    private Notification info(String text,boolean retry) {
        Intent open=retry? SwitchPanel.intent(this,SwitchPanel.POWER)
            : new Intent(this,Panel.class).setAction(Link.RESUME);
        int flags=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;
        PendingIntent tap=PendingIntent.getActivity(this,retry?24:23,open,flags);
        PendingIntent disable=PendingIntent.getService(this,25,new Intent(this,PowerWatch.class)
                .setAction(DISABLE),flags);
        return new Notification.Builder(this,CHANNEL)
                .setSmallIcon(R.drawable.ic_gauge).setContentTitle("Panel Y  ·  Automatyka")
                .setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text))
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setOngoing(true).setOnlyAlertOnce(true).setContentIntent(tap)
                .addAction(new Notification.Action.Builder(null,"Wyłącz automatykę",disable).build()).build();
    }
    private void post(String text,boolean retry) {
        if (text.equals(lastMessage)) return;
        lastMessage=text;
        try { getSystemService(NotificationManager.class).notify(NOTICE,info(text,retry)); }
        catch (RuntimeException ignored) { }
    }
    @Override public void onCreate() {
        super.onCreate();
        service=this;
        getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel(CHANNEL,"Automatyka jazdy",NotificationManager.IMPORTANCE_LOW));
    }
    @Override public int onStartCommand(Intent i,int flags,int id) {
        if (i!=null && DISABLE.equals(i.getAction())) {
            disable(this);
            return START_NOT_STICKY;
        }
        if (!enabled(this)) { stopSelf(); return START_NOT_STICKY; }
        if (registered) return START_STICKY;
        try {
            startForeground(NOTICE,info("Uruchamiam automatykę…",false));
            IntentFilter f=new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
            f.addAction(Intent.ACTION_POWER_CONNECTED);
            f.addAction(Intent.ACTION_POWER_DISCONNECTED);
            f.addAction(Intent.ACTION_USER_PRESENT);
            f.addAction(Intent.ACTION_SCREEN_ON);
            if (Build.VERSION.SDK_INT>=33) registerReceiver(receiver,f,Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(receiver,f);
            registered=true;
            Link.watchers.add(observer);
            setup();
            Link.refresh();
        } catch (RuntimeException e) {
            disable(this); return START_NOT_STICKY;
        }
        return START_STICKY;
    }
    @Override public IBinder onBind(Intent intent) { return null; }
    @Override public void onDestroy() {
        if (radio!=null) radio.close();
        StopBridge.cancel();
        if (registered) unregisterReceiver(receiver);
        registered=false;
        Link.watchers.remove(observer);
        ui.removeCallbacksAndMessages(null);
        if (service==this) service=null;
        stopForeground(STOP_FOREGROUND_REMOVE);
        Link.refresh();
        super.onDestroy();
    }
}
