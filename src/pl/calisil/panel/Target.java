package pl.calisil.panel;

import android.content.*;
import android.content.pm.*;
import android.database.Cursor;
import android.net.Uri;
import java.util.List;

final class Target {
    static final String PKG = "pl.neptis.yanosik.mobi.android";
    static final String CAR = "androidx.car.app.CarAppService";
    static final String NAV = "androidx.car.app.category.NAVIGATION";
    static final String KNOWN = "pl.neptis.features.androidauto.nav.AutoService";
    String version, service, error;
    Intent launch;

    Target(Context app) {
        PackageManager pm = app.getPackageManager();
        try {
            PackageInfo p = pm.getPackageInfo(PKG, 0);
            version = p.versionName + "  ·  " + p.getLongVersionCode();
            launch = pm.getLaunchIntentForPackage(PKG);
            if (launch == null) {
                error = "Nie można otworzyć Yanosika. Sprawdź, czy aplikacja jest włączona.";
                return;
            }
            Intent query = new Intent(CAR).setPackage(PKG);
            List<ResolveInfo> list = pm.queryIntentServices(query, 0);
            String candidate = null;
            int count = 0;
            for (ResolveInfo r : list) {
                ServiceInfo s = r.serviceInfo;
                if (s == null || !PKG.equals(s.packageName) || !s.exported || !s.enabled
                    || (s.permission != null && !s.permission.isEmpty())) continue;
                if (KNOWN.equals(s.name)) { service = KNOWN; break; }
                candidate = s.name;
                count++;
            }
            if (service == null && count == 1) service = candidate;
            if (service == null) error = "Nie znaleziono jednej dostępnej usługi Android Auto w tej wersji Yanosika.";
        } catch (PackageManager.NameNotFoundException e) {
            error = "Zainstaluj oficjalnego Yanosika zgodnego z tym telefonem, a potem uruchom go i skonfiguruj.";
        } catch (RuntimeException e) {
            error = "Android nie udostępnił informacji o aplikacji Yanosik.";
        }
    }

    Intent binding() {
        return new Intent(CAR).setClassName(PKG, service);
    }

    // Only read the public AndroidX projection flag to avoid switching during a real connection.
    static boolean projecting(Context c) {
        String key = "CarConnectionState";
        try {
            if (c.getPackageManager().resolveContentProvider("androidx.car.app.connection",0) == null)
                return false;
            try (Cursor cur = c.getContentResolver().query(Uri.parse("content://androidx.car.app.connection"),
                       new String[]{key},null,null,null)) {
                if (cur == null || !cur.moveToFirst()) return false;
                int col = cur.getColumnIndex(key);
                return col >= 0 && cur.getInt(col) == 2;
            }
        } catch (RuntimeException e) { return false; }
    }
}
