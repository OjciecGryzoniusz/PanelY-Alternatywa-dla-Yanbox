package pl.calisil.panel;

import android.content.Context;
import android.content.Intent;

/** Internal operations only. A charger event or a retry must never toggle an active session off. */
public final class SwitchPanel extends Panel {
    static final String POWER="pl.calisil.panel.POWER", TILE="pl.calisil.panel.TILE";
    static Intent intent(Context c,String action) {
        return new Intent(c,SwitchPanel.class).setAction(action)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
    }
}
