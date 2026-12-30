package pl.calisil.panel;

import android.content.*;
import android.hardware.usb.*;
import android.widget.Toast;

public final class UsbAccess extends BroadcastReceiver {
    @Override public void onReceive(Context context,Intent intent){
        try{
            UsbDevice d=Adapters.selected(context,new Car(context)).getDevice();
            boolean ok=context.getSystemService(UsbManager.class).hasPermission(d);
            Toast.makeText(context,ok?"USB gotowe. Wybierz Połącz.":"Brak dostępu do USB",Toast.LENGTH_SHORT).show();
        }catch(Exception ignored){}
    }
}
