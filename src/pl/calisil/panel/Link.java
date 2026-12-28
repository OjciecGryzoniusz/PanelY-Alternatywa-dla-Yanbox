package pl.calisil.panel;

import android.app.*;
import android.content.*;
import android.os.*;
import java.util.LinkedHashSet;

public final class Link extends Service implements ServiceConnection {
    static final String CHANNEL = "panel";
    static final String END = "pl.calisil.panel.END";
    static final int OFF=0, STARTING=1, ON=2, CLOSING=3;
    // All state is in this process and changed on the main looper. No persistent "on" bit.
    static int state = OFF;
    static String problem;
    static final Handler ui = new Handler(Looper.getMainLooper());
    static final LinkedHashSet<Runnable> watchers = new LinkedHashSet<>();
    private boolean bound, closing;
    private static Link owner;
    private final Runnable timeout = () -> close("Brak odpowiedzi Yanosika. Otwórz go ręcznie i spróbuj ponownie.");
    static void publish(int next, String message) {
        state = next;
        problem = message;
        for (Runnable r: watchers.toArray(new Runnable[0])) r.run();
    }
    static void begin(Context c) {
        if (state != OFF) return;
        publish(STARTING,null);
        try {
            c.startForegroundService(new Intent(c, Link.class));
        } catch (RuntimeException e) {
            publish(OFF,"System nie pozwolił uruchomić usługi. Spróbuj z otwartej aplikacji Panel Y.");
        }
    }
    static void end() {
        if (owner != null) owner.close(null);
        else if (state == STARTING) publish(OFF,null);
    }

    private Notification info(boolean ready) {
        PendingIntent open = PendingIntent.getActivity(this, 1, new Intent(this, Panel.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent stop = PendingIntent.getService(this, 2, new Intent(this,Link.class).setAction(END),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Builder(this,CHANNEL)
                .setSmallIcon(R.drawable.ic_gauge).setOngoing(true).setOnlyAlertOnce(true)
                .setContentTitle(ready ? "Yanosik AA  ·  usługa połączona" : "Łączenie z Yanosikiem…")
                .setContentText("Rozłączenie może zakończyć trasę.")
                .setContentIntent(open).setColor(0xFFFFCC43)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .addAction(new Notification.Action.Builder(null,"Rozłącz",stop).build())
                .build();
    }
    @Override public void onCreate() {
        super.onCreate();
        owner=this;
        getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel(CHANNEL,"Tryb AA",NotificationManager.IMPORTANCE_LOW));
    }
    @Override public int onStartCommand(Intent intent, int flags, int id) {
        if (intent == null || END.equals(intent.getAction())) {
            close(null);
            return START_NOT_STICKY;
        }
        if (bound || closing) return START_NOT_STICKY;
        try {
            startForeground(12,info(false));
            if (state != STARTING) { close(null); return START_NOT_STICKY; }
            Target t = new Target(this);
            if (t.error != null) { close(t.error); return START_NOT_STICKY; }
            ui.postDelayed(timeout,45000);
            new Thread(() -> {
                boolean projected = Target.projecting(this);
                ui.post(() -> {
                    if (owner != this || closing || state != STARTING) return;
                    if (projected) {
                        close("Wykryto aktywne Android Auto. Rozłącz samochód przed testem.");
                        return;
                    }
                    try {
                        bound = bindService(t.binding(),this,Context.BIND_AUTO_CREATE);
                        if (!bound) close("Yanosik nie udostępnił połączenia z usługą.");
                    } catch (RuntimeException e) {
                        close("Android nie pozwolił połączyć się z usługą Yanosika.");
                    }
                });
            },"PanelCheck").start();
        } catch (RuntimeException e) {
            close("Nie udało się uruchomić usługi pierwszoplanowej.");
        }
        return START_NOT_STICKY;
    }
    @Override public IBinder onBind(Intent i) { return null; }
    @Override public void onServiceConnected(ComponentName name, IBinder binder) {
        if (!bound || closing || owner != this) return;
        ui.removeCallbacks(timeout);
        // No calls to the remote binder. Android Auto rendering is never started here.
        if (!Target.PKG.equals(name.getPackageName())) { close("Nieprawidłowa usługa."); return; }
        getSystemService(NotificationManager.class).notify(12, info(true));
        publish(ON,null);
    }
    @Override public void onServiceDisconnected(ComponentName name) { close("Utracono połączenie z Yanosikiem."); }
    @Override public void onBindingDied(ComponentName name) { close("Połączenie wygasło. Włącz tryb ponownie."); }
    @Override public void onNullBinding(ComponentName name) { close("Ta wersja Yanosika odrzuciła połączenie."); }

    private void release() {
        ui.removeCallbacks(timeout);
        if (bound) {
            bound = false;
            try { unbindService(this); } catch (IllegalArgumentException ignored) { }
        }
        stopForeground(STOP_FOREGROUND_REMOVE);
    }
    private void close(String reason) {
        if (closing || owner != this) return;
        closing=true;
        publish(CLOSING,reason);
        release();
        stopSelf();
    }
    @Override public void onDestroy() {
        closing=true;
        release();
        if (owner == this) {
            owner=null;
            // The other package closes its previous task on unbind. Let it finish first.
            if (state != CLOSING) publish(CLOSING, "Usługa została zatrzymana.");
            ui.postDelayed(() -> {
                if (owner == null && state == CLOSING) publish(OFF, problem);
            },750);
        }
        super.onDestroy();
    }
}
