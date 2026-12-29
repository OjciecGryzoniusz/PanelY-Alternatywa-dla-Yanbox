package pl.calisil.panel;

import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Build;
import java.util.*;

/** Observe only the selected bonded device. There is no discovery or active connection. */
final class Radio extends BroadcastReceiver {
    static final String PERMISSION="android.permission.BLUETOOTH_CONNECT";
    static boolean allowed(Context c) {
        return Build.VERSION.SDK_INT<31 || c.checkSelfPermission(PERMISSION)==PackageManager.PERMISSION_GRANTED;
    }
    static BluetoothAdapter adapter(Context c) {
        BluetoothManager m=c.getSystemService(BluetoothManager.class);
        return m==null?null:m.getAdapter();
    }
    static boolean on(Context c) {
        if (!allowed(c)) return false;
        try { BluetoothAdapter a=adapter(c); return a!=null && a.isEnabled(); }
        catch(RuntimeException e) { return false; }
    }
    static List<BluetoothDevice> paired(Context c) {
        List<BluetoothDevice> out=new ArrayList<>();
        if (!on(c)) return out;
        try {
            out.addAll(adapter(c).getBondedDevices());
            out.sort((x,y)->name(x).compareToIgnoreCase(name(y)));
        } catch(RuntimeException e) { out.clear(); }
        return out;
    }
    static String name(BluetoothDevice d) {
        try {
            String name=d.getName();
            if (name!=null && !name.trim().isEmpty()) return name;
        } catch (RuntimeException ignored) {}
        return "Urządzenie Bluetooth";
    }
    static String suffix(String address) {
        return address==null || address.length()<5 ? "" : "  ·  "+address.substring(address.length()-5);
    }
    interface Listener { void changed(boolean connected); }
    private final Context app;
    private final Listener listener;
    private final String address;
    private boolean listening;
    private int revision;
    Radio(Context c,String address,Listener listener) {
        this.app=c; this.address=address; this.listener=listener;
    }
    void register() {
        IntentFilter f=new IntentFilter(BluetoothDevice.ACTION_ACL_CONNECTED);
        f.addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED);
        f.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
        f.addAction(BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED);
        f.addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED);
        // Bluetooth comes from a privileged UID separate from the system. All these actions are protected.
        if (Build.VERSION.SDK_INT>=33) app.registerReceiver(this,f,Context.RECEIVER_EXPORTED);
        else app.registerReceiver(this,f);
        listening=true;
        probe();
    }
    void close() {
        if (listening) app.unregisterReceiver(this);
        listening=false; revision++;
    }
    void probe() {
        if (!listening || !on(app)) return;
        final BluetoothAdapter a=adapter(app);
        final int request=revision;
        BluetoothProfile.ServiceListener verifier=new BluetoothProfile.ServiceListener() {
            @Override public void onServiceConnected(int kind,BluetoothProfile proxy) {
                try {
                    if (listening && request==revision && allowed(app)) {
                        for(BluetoothDevice d:proxy.getConnectedDevices()) if (address.equals(d.getAddress())) {
                            listener.changed(true); break;
                        }
                    }
                } catch(RuntimeException ignored) {
                } finally {
                    try { a.closeProfileProxy(kind,proxy); } catch(RuntimeException ignored) {}
                }
            }
            @Override public void onServiceDisconnected(int kind) {}
        };
        for(int p:new int[]{BluetoothProfile.HEADSET,BluetoothProfile.A2DP}) {
            try { a.getProfileProxy(app,verifier,p); } catch(RuntimeException ignored) {}
        }
    }
    private void signal(boolean v) { revision++;listener.changed(v); }
    @Override public void onReceive(Context c,Intent i) {
        if (!listening) return;
        String action=i.getAction();
        if (!allowed(c)) { signal(false);return; }
        if (BluetoothAdapter.ACTION_STATE_CHANGED.equals(action)) {
            int state=i.getIntExtra(BluetoothAdapter.EXTRA_STATE,-1);
            if (state==BluetoothAdapter.STATE_OFF || state==BluetoothAdapter.STATE_TURNING_OFF) signal(false);
            if (state==BluetoothAdapter.STATE_ON) probe();
            return;
        }
        BluetoothDevice d=i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
        if(d==null || !address.equals(d.getAddress())) return;
        if(BluetoothDevice.ACTION_ACL_CONNECTED.equals(action)) signal(true);
        else if(BluetoothDevice.ACTION_ACL_DISCONNECTED.equals(action)) signal(false);
        else if(BluetoothDevice.ACTION_BOND_STATE_CHANGED.equals(action) &&
                i.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE,-1)==BluetoothDevice.BOND_NONE) signal(false);
        else if(BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED.equals(action)) {
            int state=i.getIntExtra(BluetoothAdapter.EXTRA_CONNECTION_STATE,-1);
            if (state==BluetoothAdapter.STATE_CONNECTED) signal(true);
            if (state==BluetoothAdapter.STATE_DISCONNECTED) signal(false);
        }
    }
}
