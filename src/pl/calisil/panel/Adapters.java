package pl.calisil.panel;

import android.bluetooth.*;
import android.content.*;
import android.hardware.usb.*;
import android.net.*;
import com.hoho.android.usbserial.driver.*;
import java.util.*;
import java.io.*;
import javax.net.SocketFactory;

final class Adapters {
    static List<UsbSerialDriver> usb(Context c){
        UsbManager m=c.getSystemService(UsbManager.class);
        return m==null?Collections.emptyList():UsbSerialProber.getDefaultProber().findAllDrivers(m);
    }
    static String usbKey(UsbDevice d){return d.getVendorId()+":"+d.getProductId();}
    static UsbSerialDriver selected(Context c,Car car)throws IOException{
        List<UsbSerialDriver> matches=new ArrayList<>();
        for(UsbSerialDriver d:usb(c))if(usbKey(d.getDevice()).equals(car.s("device3","")))matches.add(d);
        if(matches.size()==1)return matches.get(0);
        for(UsbSerialDriver d:matches)if(d.getDevice().getDeviceName().equals(car.s("usbPath","")))return d;
        throw new IOException("Wybierz podłączony adapter USB");
    }
    static Elm.Transport build(Context c,Car car)throws IOException{
        int type=car.i("type",0);
        if(!car.ready())throw new IOException("Wybierz adapter w ustawieniach OBD");
        if(type==2){
            String ip=car.s("ip","192.168.0.10");SocketFactory factory=SocketFactory.getDefault();
            if(!ip.equals("127.0.0.1")){
                ConnectivityManager cm=c.getSystemService(ConnectivityManager.class);
                for(Network net:cm.getAllNetworks()){
                    NetworkCapabilities caps=cm.getNetworkCapabilities(net);
                    if(caps!=null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)){
                        factory=net.getSocketFactory();break;
                    }
                }
            }
            return new TcpObd(ip,car.i("port",35000),factory);
        }
        if(type==3){
            UsbSerialDriver d=selected(c,car);UsbManager m=c.getSystemService(UsbManager.class);
            if(!m.hasPermission(d.getDevice()))throw new IOException("Wybierz USB i przyznaj dostęp Androida");
            int index=car.i("usbPort",0);
            if(index<0||index>=d.getPorts().size())throw new IOException("Nie ma takiego portu USB");
            UsbSerialPort p=d.getPorts().get(index);
            return new LinePort(){
                volatile UsbDeviceConnection conn;
                void start()throws IOException {
                    conn=m.openDevice(d.getDevice());
                    if(conn==null)throw new IOException("Brak dostępu USB");
                    p.open(conn);p.setParameters(car.i("baud",38400),8,UsbSerialPort.STOPBITS_1,UsbSerialPort.PARITY_NONE);
                    try{p.setDTR(true);p.setRTS(true);}catch(UnsupportedOperationException ignored){}
                }
                void send(byte[] b)throws IOException{p.write(b,car.timeout());}
                int receive(byte[] b,int wait)throws IOException{return p.read(b,Math.min(500,wait));}
                void shut(){try{if(p.isOpen())p.close();}catch(Exception ignored){} if(conn!=null)conn.close();}
            };
        }
        if(!Radio.on(c))throw new IOException("Włącz Bluetooth i sprawdź dostęp Panelu Y");
        BluetoothDevice d=Radio.adapter(c).getRemoteDevice(car.s("device"+type,""));
        if(type==1)return new BlePort(c,d,car.s("bleTx",""),car.s("bleRx",""));
        return new LinePort(){
            volatile BluetoothSocket socket;
            void start()throws IOException{
                socket=d.createRfcommSocketToServiceRecord(UUID.fromString("00001101-0000-1000-8000-00805f9b34fb"));socket.connect();
            }
            void send(byte[] b)throws IOException{socket.getOutputStream().write(b);}
            int receive(byte[] b,int wait)throws IOException{return socket.getInputStream().read(b);}
            void shut(){try{if(socket!=null)socket.close();}catch(IOException ignored){}}
        };
    }
}

