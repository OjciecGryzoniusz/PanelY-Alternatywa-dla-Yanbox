package pl.calisil.panel;

import android.os.Binder;
import java.util.concurrent.TimeUnit;

/** Non-daemon Shizuku user service. One fixed operation for the caller's Android profile. */
public final class TripEnd extends ITripEnd.Stub {
    public TripEnd() {}
    @Override public int stopYanosik() {
        int caller=Binder.getCallingUid();
        if (caller<10000) return -1;
        int user=caller/100000;
        java.lang.Process p=null;
        try {
            p=new ProcessBuilder("/system/bin/am","force-stop","--user",Integer.toString(user),Target.PKG)
                .redirectErrorStream(true).start();
            if (!p.waitFor(5,TimeUnit.SECONDS)) { p.destroyForcibly(); return -2; }
            if(p.exitValue()!=0 || p.getInputStream().read()!=-1) return -3;
            return 0;
        } catch(Exception failure) {return -4;}
        finally { if(p!=null) p.destroy(); }
    }
    @Override public void destroy() { System.exit(0); }
}
