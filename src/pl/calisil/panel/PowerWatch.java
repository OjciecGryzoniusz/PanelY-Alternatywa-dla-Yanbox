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
    private boolean registered,connected,waiting,announced;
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
        return enabled(c) && running() && service.waiting && service.connected && plugged(c) && unlocked(c);
    }
    static boolean enable(Context c,String version) {
        Palette.prefs(c).edit().putBoolean(ENABLED,true).putString(APPROVED,version).apply();
        try { c.startForegroundService(new Intent(c,PowerWatch.class)); return true; }
        catch (RuntimeException ex) { disable(c); return false; }
    }
    static void disable(Context c) {
        Palette.prefs(c).edit().remove(ENABLED).remove(APPROVED).apply();
        if (service!=null) service.cancelPending();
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
            if (Intent.ACTION_BOOT_COMPLETED.equals(i.getAction()) ||
                    Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction())) restore(c);
        }
    }
    private final Runnable detach=()->{
        if (!enabled(this) || connected || plugged(this)) return;
        if (Link.fromPower()) Link.end();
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
            if (Intent.ACTION_BATTERY_CHANGED.equals(a)) edge(isPlugged(i));
            else if (Intent.ACTION_POWER_CONNECTED.equals(a)) edge(true);
            else if (Intent.ACTION_POWER_DISCONNECTED.equals(a)) edge(false);
            else if (waiting && connected && !announced) {
                ui.removeCallbacks(attach);
                ui.postDelayed(attach,450);
            }
        }
    };
    private void edge(boolean now) {
        if (connected==now) return;
        connected=now;
        ui.removeCallbacks(detach);
        cancelPending();
        if (!now) {
            // A short loss of contact shouldn't end an established session.
            ui.postDelayed(detach,1800);
        } else if (Link.state==Link.OFF || Link.state==Link.CLOSING) {
            waiting=true;
            ui.postDelayed(attach,1200);
        }
        sessionChanged();
    }
    private void cancelPending() {
        waiting=false;
        announced=false;
        ui.removeCallbacks(attach);
        ui.removeCallbacks(checkLaunch);
    }
    private void attempt() {
        if (!enabled(this) || !waiting || !connected || !plugged(this) || announced) return;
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
        if (Link.state!=Link.OFF && Link.state!=Link.CLOSING) {
            cancelPending();
            post(Link.fromPower()?"Po odłączeniu ładowarki wyłączę widok AA.":"Trwa ręczna sesja. Odłączenie jej nie przerwie.",false);
        } else if (!connected) post("Czekam na podłączenie ładowarki.",false);
        else if (waiting && Link.state==Link.OFF) {
            ui.removeCallbacks(attach);
            ui.postDelayed(attach,1200);
        } else if (!waiting) post("Start po następnym podłączeniu ładowarki.",false);
    }
    private Notification info(String text,boolean retry) {
        Intent open=retry? SwitchPanel.intent(this,SwitchPanel.POWER)
            : new Intent(this,Panel.class).setAction(Link.RESUME);
        int flags=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;
        PendingIntent tap=PendingIntent.getActivity(this,retry?24:23,open,flags);
        PendingIntent disable=PendingIntent.getService(this,25,new Intent(this,PowerWatch.class)
                .setAction(DISABLE),flags);
        return new Notification.Builder(this,CHANNEL)
                .setSmallIcon(R.drawable.ic_gauge).setContentTitle("Panel Y  ·  Ładowarka")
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
                new NotificationChannel(CHANNEL,"Sterowanie ładowarką",NotificationManager.IMPORTANCE_LOW));
    }
    @Override public int onStartCommand(Intent i,int flags,int id) {
        if (i!=null && DISABLE.equals(i.getAction())) {
            disable(this);
            return START_NOT_STICKY;
        }
        if (!enabled(this)) { stopSelf(); return START_NOT_STICKY; }
        if (registered) return START_STICKY;
        try {
            startForeground(NOTICE,info("Obserwuję podłączenie ładowarki.",false));
            // Enabling the switch on a phone that's charging is not a new connection.
            connected=plugged(this);
            IntentFilter f=new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
            f.addAction(Intent.ACTION_POWER_CONNECTED);
            f.addAction(Intent.ACTION_POWER_DISCONNECTED);
            f.addAction(Intent.ACTION_USER_PRESENT);
            f.addAction(Intent.ACTION_SCREEN_ON);
            if (Build.VERSION.SDK_INT>=33) registerReceiver(receiver,f,Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(receiver,f);
            registered=true;
            Link.watchers.add(observer);
            sessionChanged();
            Link.refresh();
        } catch (RuntimeException e) {
            disable(this); return START_NOT_STICKY;
        }
        return START_STICKY;
    }
    @Override public IBinder onBind(Intent intent) { return null; }
    @Override public void onDestroy() {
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
