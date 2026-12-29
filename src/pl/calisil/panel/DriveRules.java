package pl.calisil.panel;

/** Pure rules shared with host-side regression tests. */
final class DriveRules {
    static final int CABLE=0, RADIO=1, BOTH=2;
    static final String[] MODES={"Ładowarka","Bluetooth","Ładowarka i Bluetooth"};
    static int limit(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
    static boolean matches(int mode,boolean plug,boolean bt) {
        switch(mode) {
            case CABLE: return plug;
            case RADIO: return bt;
            case BOTH: return plug && bt;
            default: return false;
        }
    }
    static boolean day(int now,int from,int until) {
        return from<until ? now>=from && now<until : now>=from || now<until;
    }
    static int level(int percent) { return Math.round(limit(percent,5,100)*2.55f); }
    static boolean autoEnd(boolean byRule,boolean enabled,boolean matched) {
        return byRule && enabled && !matched;
    }
}
