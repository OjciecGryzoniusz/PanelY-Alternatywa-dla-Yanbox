package pl.calisil.panel;

import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.widget.Toast;
import rikka.shizuku.Shizuku;

final class StopBridge implements ServiceConnection {
    static final int REQUEST=222;
    private static StopBridge job;
    private final Context app;
    private final Shizuku.UserServiceArgs spec;
    private boolean bound;
    private final Runnable timeout=()->finish(false);
    static boolean enabled(Context c) { return Palette.prefs(c).getBoolean("force.stop",false); }
    static boolean available() {
        try { return Shizuku.pingBinder() && !Shizuku.isPreV11() && Shizuku.getVersion()>=12; }
        catch(RuntimeException e) {return false;}
    }
    static boolean permitted() {
        try { return available() && Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED; }
        catch(RuntimeException e) {return false;}
    }
    private StopBridge(Context c) {
        app=c.getApplicationContext();
        spec=new Shizuku.UserServiceArgs(new ComponentName(app,TripEnd.class))
                .daemon(false).debuggable(false).processNameSuffix("tripEnd").version(6);
    }
    private static void warn(Context c) {
        Toast.makeText(c,"Tryb AA rozłączony. Nie udało się zamknąć Yanosika. Sprawdź Shevery lub Shizuku.",Toast.LENGTH_LONG).show();
    }
    private boolean valid() {
        return job==this && enabled(app) && PowerWatch.canForceStop() && permitted();
    }
    static void cancel() {
        if(job!=null) job.finish(true);
    }
    static void endTrip(Context c) {
        cancel();
        if(!enabled(c) || !PowerWatch.canForceStop()) return;
        if(!permitted()) {warn(c);return;}
        StopBridge b=new StopBridge(c);
        job=b;
        Link.ui.postDelayed(b.timeout,12000);
        Link.ui.postDelayed(()->{
            if (!b.valid()) {b.finish(true);return;}
            try {
                b.bound=true;
                Shizuku.bindUserService(b.spec,b);
            } catch (RuntimeException e) { b.finish(false); }
        },400);
    }
    private void finish(boolean ok) {
        if(job!=this) return;
        job=null;
        Link.ui.removeCallbacks(timeout);
        if(bound) {
            try { Shizuku.unbindUserService(spec,this,true); } catch(RuntimeException ignored) {}
        }
        if(!ok) warn(app);
    }
    @Override public void onServiceConnected(ComponentName name,IBinder remote) {
        if (!valid()) { finish(true);return; }
        new Thread(()->{
            boolean projected=Target.projecting(app);
            Link.ui.post(()->{
                if(projected || !valid()) {finish(true);return;}
                new Thread(()->{
                    try {
                        int code=ITripEnd.Stub.asInterface(remote).stopYanosik();
                        Link.ui.post(()->finish(code==0));
                    } catch(Exception e) {Link.ui.post(()->finish(false));}
                },"PanelEnd").start();
            });
        },"PanelProjection").start();
    }
    @Override public void onServiceDisconnected(ComponentName name) {finish(false);}
}
