package pl.calisil.panel;

import android.content.*;
import java.net.URL;
import java.io.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

/** One anonymous release-list request. No installer, background job or device identifiers. */
final class Updates {
    private static final String REPO="OjciecGryzoniusz/PanelY-Alternatywa-dla-Yanbox";
    static final String PAGE="https://github.com/"+REPO+"/releases";
    private static final String API="https://api.github.com/repos/"+REPO+"/releases?per_page=50";
    private static final String[] errors=new String[2];
    private static final boolean[] running=new boolean[2];
    static boolean beta(Context c) { return Palette.prefs(c).getBoolean("includeBeta",false); }
    static boolean automatic(Context c) { return Palette.prefs(c).getBoolean("autoUpdates",false); }
    private static int channel(Context c) { return beta(c)?1:0; }
    static boolean checking(Context c) { return running[channel(c)]; }
    static String installed(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName; }
        catch(Exception e) { return "3.0-alpha1"; }
    }
    private static Versions cached(Context c) {
        return Versions.parse(Palette.prefs(c).getString("release."+channel(c),""));
    }
    static boolean newer(Context c) {
        Versions latest=cached(c), current=Versions.parse(installed(c));
        return latest!=null && current!=null && latest.compareTo(current)>0;
    }
    static String url(Context c) { return newer(c)?PAGE+"/tag/"+cached(c).tag:PAGE; }
    static String message(Context c) {
        if(checking(c)) return "Sprawdzam wydania na GitHubie…";
        String error=errors[channel(c)];
        if(error!=null) return error;
        Versions best=cached(c);
        if(best==null) return Palette.prefs(c).contains("release."+channel(c))?
                "Brak wydań w tym kanale.":"Nie sprawdzano jeszcze tego kanału.";
        return newer(c)?"Dostępna aktualizacja  ·  "+best.tag:
                "Brak nowszej wersji. Ostatnie wydanie w tym kanale to "+best.tag+".";
    }
    static void check(Context context,boolean manual) {
        Context c=context.getApplicationContext();
        int n=channel(c);
        SharedPreferences p=Palette.prefs(c);
        long now=System.currentTimeMillis(),elapsed=now-p.getLong("check."+n,0);
        if(running[n] || (!manual && (!automatic(c) || (elapsed>=0 && elapsed<86400000L)))) return;
        p.edit().putLong("check."+n,now).apply();
        running[n]=true;
        Link.refresh();
        new Thread(()->{
            try {
                String result=fetch(n==1);
                Link.ui.post(()->{
                    p.edit().putString("release."+n,result).apply();
                    errors[n]=null;running[n]=false;Link.refresh();
                });
            } catch(Exception problem) {
                Link.ui.post(()->{
                    errors[n]="Nie udało się sprawdzić wydań. Spróbuj później lub otwórz GitHub.";
                    running[n]=false;Link.refresh();
                });
            }
        },"PanelUpdates").start();
    }
    static String select(JSONArray data,boolean beta) throws JSONException {
        Versions best=null;
        for(int i=0;i<data.length();i++) {
            JSONObject r=data.getJSONObject(i);
            best=Versions.pick(best,r.optString("tag_name",""),r.optBoolean("draft",true),
                    r.optBoolean("prerelease",true),beta);
        }
        return best==null?"":best.tag;
    }
    private static String fetch(boolean beta) throws Exception {
        HttpsURLConnection http=(HttpsURLConnection)new URL(API).openConnection();
        try {
            http.setInstanceFollowRedirects(false);
            http.setConnectTimeout(6500);
            http.setReadTimeout(6500);
            http.setRequestProperty("User-Agent","Panel-Y");
            http.setRequestProperty("Accept","application/vnd.github+json");
            if(http.getResponseCode()!=200) throw new IOException();
            try(InputStream in=http.getInputStream(); ByteArrayOutputStream body=new ByteArrayOutputStream()) {
                byte[] buffer=new byte[8192];
                for(int n;(n=in.read(buffer))!=-1;) {
                    if(body.size()+n>1048576) throw new IOException();
                    body.write(buffer,0,n);
                }
                return select(new JSONArray(body.toString("UTF-8")),beta);
            }
        } finally { http.disconnect(); }
    }
}
