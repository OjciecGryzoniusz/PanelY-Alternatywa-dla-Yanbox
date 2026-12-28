package pl.calisil.panel;

import android.app.AutomaticZenRule;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.service.notification.Condition;
import android.service.notification.ConditionProviderService;
import java.util.Map;

/** Use a dedicated, temporary DND rule. Never change stream levels or end someone else's DND. */
@SuppressWarnings("deprecation")
public final class Quiet extends ConditionProviderService {
    private static final Uri ID = Uri.parse("condition://pl.calisil.panel/drive");
    private static final String LABEL = "Panel Y · jazda";
    private static boolean requested;
    private static Quiet provider;
    private static final int SILENT = NotificationManager.INTERRUPTION_FILTER_NONE;

    static boolean allowed(Context c) {
        try { return c.getSystemService(NotificationManager.class).isNotificationPolicyAccessGranted(); }
        catch (RuntimeException e) { return false; }
    }
    static boolean enabled(Context c) { return Palette.prefs(c).getBoolean("silence", false); }
    static boolean active(Context c) {
        try { return c.getSystemService(NotificationManager.class).getCurrentInterruptionFilter() == SILENT; }
        catch (RuntimeException e) { return false; }
    }
    static boolean requested() { return requested; }
    private static Condition condition(boolean on) {
        return new Condition(ID, LABEL, on ? Condition.STATE_TRUE : Condition.STATE_FALSE);
    }
    static boolean begin(Context c) {
        if (!enabled(c)) return true;
        if (!allowed(c)) return false;
        if (requested) return true;
        if (!end(c)) return false;
        try {
            NotificationManager m = c.getSystemService(NotificationManager.class);
            AutomaticZenRule rule;
            if (Build.VERSION.SDK_INT >= 29) {
                rule = new AutomaticZenRule(LABEL, null, new ComponentName(c,Panel.class),
                        ID, null, SILENT, true);
            } else {
                rule = new AutomaticZenRule(LABEL,new ComponentName(c,Quiet.class), ID, SILENT,true);
            }
            requested=true;
            // Save before calling the system so an interrupted process can clean up on restart.
            if (!Palette.prefs(c).edit().putBoolean("ownRule",true).commit()) {
                requested=false;
                return false;
            }
            String key=m.addAutomaticZenRule(rule);
            if (key==null) { end(c); return false; }
            if (Build.VERSION.SDK_INT>=29) m.setAutomaticZenRuleState(key,condition(true));
            else if (provider!=null) provider.notifyCondition(condition(true));
            return true;
        } catch (RuntimeException failure) {
            end(c);
            return false;
        }
    }
    static boolean end(Context c) {
        requested=false;
        if (!Palette.prefs(c).getBoolean("ownRule",false)) return true;
        if (!allowed(c)) return false;
        try {
            NotificationManager m=c.getSystemService(NotificationManager.class);
            if (Build.VERSION.SDK_INT<29 && provider!=null)
                provider.notifyCondition(condition(false));
            for (Map.Entry<String,AutomaticZenRule> e:m.getAutomaticZenRules().entrySet()) {
                if (!ID.equals(e.getValue().getConditionId())) continue;
                if (Build.VERSION.SDK_INT>=29) {
                    try { m.setAutomaticZenRuleState(e.getKey(),condition(false)); }
                    catch (RuntimeException ignored) { /* Still try removal. */ }
                }
                if (!m.removeAutomaticZenRule(e.getKey()) && m.getAutomaticZenRule(e.getKey())!=null)
                    return false;
            }
            Palette.prefs(c).edit().remove("ownRule").apply();
            return true;
        } catch (RuntimeException failure) { return false; }
    }
    @Override public void onConnected() { provider=this; }
    @Override public void onSubscribe(Uri id) {
        if (ID.equals(id) && Build.VERSION.SDK_INT<29) notifyCondition(condition(requested));
    }
    @Override public void onUnsubscribe(Uri id) { }
    @Override public void onDestroy() {
        if (provider==this) provider=null;
        super.onDestroy();
    }
}
