package pl.calisil.panel;

import android.bluetooth.*;
import android.content.Context;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import static android.bluetooth.BluetoothGattCharacteristic.*;

/** Serialized GATT setup, CCCD subscription and writes, including fragmented notifications. */
final class BlePort extends LinePort {
    private static final UUID CCC=UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");
    final Context app;final BluetoothDevice device;final String txId,rxId;
    final CountDownLatch ready=new CountDownLatch(1);
    final BlockingQueue<byte[]> chunks=new ArrayBlockingQueue<>(128);
    final BlockingQueue<Integer> written=new ArrayBlockingQueue<>(2);
    volatile BluetoothGatt gatt;volatile BluetoothGattCharacteristic tx,rx;
    volatile String problem;
    BlePort(Context c,BluetoothDevice d,String write,String read){app=c.getApplicationContext();device=d;txId=write;rxId=read;}
    private void fail(String s){problem=s;ready.countDown();chunks.offer(new byte[0]);written.offer(-1);}
    private static boolean fits(String id,BluetoothGattCharacteristic ch){
        return id.isEmpty()||id.equalsIgnoreCase(ch.getUuid().toString());
    }
    private boolean select(BluetoothGatt g){
        int score=-1;boolean tie=false;
        for(BluetoothGattService s:g.getServices()){
            String id=s.getUuid().toString().toLowerCase(Locale.ROOT);
            if(id.startsWith("000018"))continue;
            for(BluetoothGattCharacteristic w:s.getCharacteristics())if((w.getProperties()&(PROPERTY_WRITE|PROPERTY_WRITE_NO_RESPONSE))!=0&&fits(txId,w))
                for(BluetoothGattCharacteristic r:s.getCharacteristics())if((r.getProperties()&(PROPERTY_NOTIFY|PROPERTY_INDICATE))!=0&&fits(rxId,r)&&r.getDescriptor(CCC)!=null){
                    int rank=(id.startsWith("6e400001")||id.startsWith("0000ffe")||id.startsWith("0000fff")||id.startsWith("0000fee"))?5:1;
                    if(w.getUuid().toString().startsWith("0000fff2")&&r.getUuid().toString().startsWith("0000fff1"))rank+=2;
                    if(rank>score){tx=w;rx=r;score=rank;tie=false;}else if(rank==score)tie=true;
                }
        }
        return score>0&&!tie;
    }
    final BluetoothGattCallback callback=new BluetoothGattCallback(){
        @Override public void onConnectionStateChange(BluetoothGatt g,int status,int state){
            if(closed)return;
            if(status!=0||state==BluetoothProfile.STATE_DISCONNECTED){fail("Rozłączono BLE · "+status);return;}
            if(state==BluetoothProfile.STATE_CONNECTED)try{if(!g.discoverServices())fail("Brak usług BLE");}catch(RuntimeException e){fail("Brak dostępu BLE");}
        }
        @Override public void onServicesDiscovered(BluetoothGatt g,int status){
            if(closed)return;
            try{
                if(status!=0||!select(g)){fail("Sprawdź charakterystyki zapisu i odbioru BLE");return;}
                BluetoothGattDescriptor desc=rx.getDescriptor(CCC);
                desc.setValue((rx.getProperties()&PROPERTY_NOTIFY)!=0?BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE:BluetoothGattDescriptor.ENABLE_INDICATION_VALUE);
                if(!g.setCharacteristicNotification(rx,true)||!g.writeDescriptor(desc))fail("Nie można włączyć odbioru BLE");
            }catch(RuntimeException ex){fail("Problem z konfiguracją BLE");}
        }
        @Override public void onDescriptorWrite(BluetoothGatt g,BluetoothGattDescriptor d,int status){
            if(status==0)ready.countDown();else fail("Błąd subskrypcji BLE");
        }
        @Override public void onCharacteristicWrite(BluetoothGatt g,BluetoothGattCharacteristic ch,int status){if(ch==tx)written.offer(status);}
        @Override public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic ch){receiveChange(ch,ch.getValue());}
        @Override public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic ch,byte[] value){receiveChange(ch,value);}
        void receiveChange(BluetoothGattCharacteristic ch,byte[] b){
            if(!closed&&ch==rx&&b!=null&&b.length>0&&!chunks.offer(b.clone()))fail("Przepełnienie bufora BLE");
        }
    };
    void start()throws IOException{
        gatt=device.connectGatt(app,false,callback,BluetoothDevice.TRANSPORT_LE);
        try{if(gatt==null||!ready.await(17,TimeUnit.SECONDS))throw new IOException("Upłynął czas BLE");}
        catch(InterruptedException e){throw new InterruptedIOException();}
        if(problem!=null||tx==null||rx==null)throw new IOException(problem);
    }
    void send(byte[] b)throws IOException{
        if(problem!=null)throw new IOException(problem);
        tx.setWriteType((tx.getProperties()&PROPERTY_WRITE)!=0?WRITE_TYPE_DEFAULT:WRITE_TYPE_NO_RESPONSE);
        tx.setValue(b);written.clear();
        try{
            if(!gatt.writeCharacteristic(tx)||!Integer.valueOf(0).equals(written.poll(3500,TimeUnit.MILLISECONDS)))throw new IOException("Błąd zapisu BLE");
        }catch(InterruptedException e){throw new InterruptedIOException();}
    }
    int receive(byte[] b,int wait)throws IOException{
        try{
            byte[] part=chunks.poll(wait,TimeUnit.MILLISECONDS);
            if(part==null||problem!=null||part.length>b.length)throw new IOException(problem==null?"Timeout BLE":problem);
            System.arraycopy(part,0,b,0,part.length);return part.length;
        }catch(InterruptedException e){throw new InterruptedIOException();}
    }
    void shut(){
        fail("Rozłączono BLE");
        if(gatt!=null){try{gatt.disconnect();}finally{gatt.close();}}
    }
}

