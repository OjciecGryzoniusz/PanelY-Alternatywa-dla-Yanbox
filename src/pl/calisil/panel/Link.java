package pl.calisil.panel;

import android.app.*;
import android.content.*;
import android.os.*;
import android.widget.Toast;
import java.util.LinkedHashSet;

/** All state changes run on the main looper. Only a resumed Panel opens Yanosik. The service can request that Panel return. */
public final class Link extends Service implements ServiceConnection {
    static final String CHANNEL="panel";
    static final String END="pl.calisil.panel.END", RESUME="pl.calisil.panel.RESUME";
    static final int OFF=0, CHECK=1, READY=2, WARM=3, BIND=4, ON=5, CLOSING=6;
    static int state=OFF;
    static String problem;
    static final Handler ui=new Handler(Looper.getMainLooper());
    static final LinkedHashSet<Runnable> watchers=new LinkedHashSet<>();
    private boolean bound,closing,delivered,settled;
    private static boolean automatic;
    static boolean fromPower() { return automatic && state!=OFF; }
    static boolean readyToOpen() { return pending() && owner.settled; }
    static boolean allowedToFinish(Context c) {
        if (!pending()) return false;
        if (fromPower() && !PowerWatch.activeCondition(c)) { end(); return false; }
        return PowerWatch.unlocked(c);
    }
    // Yanosik may still be closing its old task when the binder callback arrives.
    // Wait for that transition. Prefer an already visible Panel, otherwise ask the
    // system to bring our private handoff activity forward exactly once.
    private final Runnable restore=this::restorePanel;
    private final Runnable settle=()->{
        if (owner!=this || !pending() || closing) return;
        settled=true;
        refresh();
        ui.postDelayed(restore,600);
    };
    private void restorePanel() {
        if (owner!=this || closing || !readyToOpen() || !allowedToFinish(this)) return;
        if (PowerWatch.permitted(this)) {
            try { startActivity(SwitchPanel.intent(this,RESUME)); }
            catch (RuntimeException ignored) { /* Notification remains actionable. */ }
        }
        if (pending()) update();
    }
    private static Link owner;
    private String checkedVersion;
    private int delay;
    private final Runnable timeout=()->close("Brak odpowiedzi. Sprawdź Yanosika i spróbuj ponownie.");
    private final Runnable connect=()->checkProjection(false);
    private final Runnable verifySound=()->{
        if (owner==this && !closing && Quiet.requested() && !Quiet.active(this)) {
            Quiet.end(this);
            warn("System nie potwierdził ciszy. Sprawdź tryb Nie przeszkadzać.");
        }
    };
    private final Runnable deliveryTimeout=()->{
        if (owner==this && !delivered && !closing)
            close("Nie udało się dokończyć startu. Spróbuj ponownie z otwartego Panelu Y.");
    };
    static int seconds(Context c) {
        return Math.max(0,Math.min(24,Palette.prefs(c).getInt("seconds",8)));
    }
    static void publish(int next,String message) {
        state=next;
        if (state==OFF) automatic=false;
        problem=message;
        refresh();
    }
    static void refresh() {
        for (Runnable r:watchers.toArray(new Runnable[0])) r.run();
    }
    static void begin(Context c,boolean byPower) {
        if (state!=OFF) return;
        StopBridge.cancel();
        ScreenPolicy.recover(c);
        automatic=byPower;
        publish(CHECK,null);
        try { c.startForegroundService(new Intent(c,Link.class)); }
        catch (RuntimeException e) { publish(OFF,"Android zablokował start. Spróbuj z otwartego Panelu Y."); }
    }
    static void end() {
        if (owner!=null) owner.close(null);
        else if (state==CHECK) publish(OFF,null);
    }
    static void failLaunch() {
        if (owner!=null) owner.close("Nie udało się otworzyć Yanosika. Sprawdź jego instalację.");
    }
    static boolean pending() { return state==ON && owner!=null && !owner.delivered; }
    static void firstLaunch(Activity panel,Target t) {
        Link s=owner;
        if (state!=READY || s==null || s.closing) return;
        if (automatic && (!PowerWatch.activeCondition(panel) || !PowerWatch.unlocked(panel))) { end(); return; }
        if (t.error!=null || !s.checkedVersion.equals(t.version)) {
            s.close("Wersja Yanosika się zmieniła. Spróbuj ponownie.");
            return;
        }
        try {
            // Keep the warm-up in Yanosik’s own task. It may close or minimize that task.
            panel.startActivity(new Intent(t.launch).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            publish(WARM,null);
            s.update();
            ui.postDelayed(s.connect,s.delay*1000L);
        } catch (RuntimeException e) { failLaunch(); }
    }
    static void delivered() {
        Link s=owner;
        if (!pending()) return;
        s.delivered=true;
        ScreenPolicy.start(s);
        ObdService.drive(s,true);
        ui.removeCallbacks(s.restore);
        ui.removeCallbacks(s.deliveryTimeout);
        syncSound();
    }
    static void syncSound() {
        Link s=owner;
        if (s==null || s.closing || state!=ON || !s.delivered) return;
        ui.removeCallbacks(s.verifySound);
        if (Quiet.enabled(s)) {
            if (!Quiet.begin(s)) { s.warn("Brak wyciszenia. Sprawdź dostęp do trybu Nie przeszkadzać."); return; }
            ui.postDelayed(s.verifySound,5000);
        } else if (!Quiet.end(s)) {
            s.warn("Sprawdź regułę Panel Y w ustawieniach dźwięku.");
            return;
        }
        publish(ON,null);
        s.update();
    }
    private void warn(String reason) {
        Toast.makeText(this,reason,Toast.LENGTH_LONG).show();
        publish(ON,reason);
        update();
    }
    private Notification info() {
        PendingIntent open=PendingIntent.getActivity(this,1,new Intent(this,Panel.class).setAction(RESUME),
                PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent stop=PendingIntent.getService(this,2,new Intent(this,Link.class).setAction(END),
                PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        String title="Łączenie z Yanosikiem…", detail="Dotknij, aby otworzyć Panel Y.";
        if (state==WARM) {
            title="Uruchamiam Yanosika";
            detail="Po "+delay+" s Panel Y włączy widok AA.";
        } else if (state==ON) {
            title=delivered ? "Yanosik AA  ·  połączono" : settled?"Dotknij, aby otworzyć widok AA":"Otwieram widok AA…";
            if (!delivered) detail="Panel Y czeka na otwarcie Yanosika.";
            if (delivered) detail=problem!=null ? problem : Quiet.requested()
                ? "Włączono regułę ciszy. Ostrzeżenia mogą być niesłyszalne."
                : fromPower() && PowerWatch.enabled(this)?"Start automatyczny · "+PowerWatch.description(this):"Rozłączenie może zakończyć trasę.";
        }
        return new Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.ic_gauge)
                .setOngoing(true).setOnlyAlertOnce(true).setContentTitle(title).setContentText(detail)
                .setContentIntent(open).setColor(Palette.accent(this))
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .addAction(new Notification.Action.Builder(null,"Rozłącz",stop).build()).build();
    }
    private void update() {
        try { getSystemService(NotificationManager.class).notify(12,info()); }
        catch (RuntimeException ignored) { }
    }
    @Override public void onCreate() {
        super.onCreate();
        owner=this;
        getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel(CHANNEL,"Tryb AA",NotificationManager.IMPORTANCE_LOW));
    }
    @Override public int onStartCommand(Intent intent,int flags,int id) {
        if (intent==null || END.equals(intent.getAction())) {
            close(null);
            return START_NOT_STICKY;
        }
        if (bound || closing) return START_NOT_STICKY;
        try {
            startForeground(12,info());
            if (state!=CHECK) { close(null); return START_NOT_STICKY; }
            Target t=new Target(this);
            if (t.error!=null) { close(t.error); return START_NOT_STICKY; }
            checkedVersion=t.version;
            delay=seconds(this);
            if (automatic && delay==0) delay=8; // cold start is mandatory for charger sessions
            ui.postDelayed(timeout,45000L+delay*1000L);
            checkProjection(delay>0);
        } catch (RuntimeException e) { close("Nie udało się uruchomić usługi."); }
        // A system restart delivers null. Only remove the rule, never reopen the drive session.
        return START_STICKY;
    }
    private void checkProjection(boolean first) {
        final int expected=state;
        new Thread(()->{
            boolean projected=Target.projecting(this);
            ui.post(()->{
                if (owner!=this || closing || state!=expected) return;
                if (automatic && !PowerWatch.activeCondition(this)) { close(null); return; }
                if (projected) { close("Odłącz Android Auto od samochodu i spróbuj ponownie."); return; }
                if (first) { publish(READY,null); return; }
                Target t=new Target(this);
                if (t.error!=null || !checkedVersion.equals(t.version)) {
                    close("Sprawdź wersję Yanosika i spróbuj ponownie."); return;
                }
                publish(BIND,null);
                update();
                try {
                    bound=bindService(t.binding(),this,Context.BIND_AUTO_CREATE);
                    if (!bound) close("Yanosik nie udostępnił połączenia z usługą.");
                } catch (RuntimeException e) { close("Android nie pozwolił połączyć się z usługą Yanosika."); }
            });
        },"PanelCheck").start();
    }
    @Override public IBinder onBind(Intent i) { return null; }
    @Override public void onServiceConnected(ComponentName name,IBinder binder) {
        if (!bound || closing || owner!=this || state!=BIND) return;
        if (!Target.PKG.equals(name.getPackageName())) { close("Nieprawidłowa usługa."); return; }
        ui.removeCallbacks(timeout);
        ui.postDelayed(deliveryTimeout,45000);
        ui.postDelayed(settle,delay==0?550:1200);
        publish(ON,null);
        update();
    }
    @Override public void onServiceDisconnected(ComponentName name) { close("Utracono połączenie z Yanosikiem."); }
    @Override public void onBindingDied(ComponentName name) { close("Połączenie wygasło. Włącz tryb ponownie."); }
    @Override public void onNullBinding(ComponentName name) { close("Yanosik odrzucił połączenie."); }
    private void release() {
        ui.removeCallbacks(timeout);
        ui.removeCallbacks(connect);
        ui.removeCallbacks(settle);
        ui.removeCallbacks(restore);
        ui.removeCallbacks(verifySound);
        ui.removeCallbacks(deliveryTimeout);
        if (bound) {
            bound=false;
            try { unbindService(this); } catch (IllegalArgumentException ignored) { }
        }
        if(delivered){delivered=false;ObdService.drive(this,false);}
        ScreenPolicy.end(this);
        if (!Quiet.end(this)) problem="Sprawdź regułę Panel Y w ustawieniach trybu Nie przeszkadzać.";
        stopForeground(STOP_FOREGROUND_REMOVE);
    }
    private void close(String reason) {
        if (closing || owner!=this) return;
        closing=true;
        publish(CLOSING,reason);
        release();
        stopSelf();
    }
    @Override public void onDestroy() {
        closing=true;
        release();
        if (owner==this) {
            owner=null;
            if (state!=CLOSING) publish(CLOSING,"Usługa została zatrzymana.");
            ui.postDelayed(()->{
                if (owner==null && state==CLOSING) publish(OFF,problem);
            },750);
        }
        super.onDestroy();
    }
}
