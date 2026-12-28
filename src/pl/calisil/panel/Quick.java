package pl.calisil.panel;

import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.*;

public final class Quick extends TileService {
    private final Runnable update = this::refresh;
    private void refresh() {
        Tile tile = getQsTile();
        if (tile == null) return;
        boolean active = Link.state == Link.ON;
        boolean busy = Link.state == Link.STARTING || Link.state == Link.CLOSING;
        tile.setLabel("Yanosik AA");
        tile.setState(busy ? Tile.STATE_UNAVAILABLE : active ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        String status = busy ? "Przełączanie…" : active ? "Połączono" : "Wyłączony";
        tile.setContentDescription("Yanosik AA. " + status);
        if (Build.VERSION.SDK_INT >= 29) tile.setSubtitle(status);
        tile.updateTile();
    }
    @Override public void onStartListening() { Link.watchers.add(update); refresh(); }
    @Override public void onStopListening() { Link.watchers.remove(update); }
    @Override public void onDestroy() { Link.watchers.remove(update); super.onDestroy(); }
    @Override public void onClick() {
        if (isLocked()) unlockAndRun(this::toggle); else toggle();
    }
    private void toggle() {
        if (Link.state != Link.OFF && Link.state != Link.ON) return;
        Intent i=new Intent(this,SwitchPanel.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this,3,i,
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        } else startActivityAndCollapse(i);
    }
}
