package pl.calisil.panel;

import java.io.*;
import java.net.*;
import javax.net.SocketFactory;

/** One user-selected local destination. Never probe arbitrary network hosts. */
final class TcpObd extends LinePort {
    final String host;final int port;final SocketFactory factory;
    volatile Socket socket;
    TcpObd(String host,int port,SocketFactory factory){this.host=host;this.port=port;this.factory=factory;}
    static boolean local(String ip){
        if(!ip.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}"))return false;
        String[] parts=ip.split("\\.");
        for(String s:parts)if(Integer.parseInt(s)>255||s.length()>1&&s.startsWith("0"))return false;
        int a=Integer.parseInt(parts[0]),b=Integer.parseInt(parts[1]);
        return (a==10||a==192&&b==168||a==172&&b>=16&&b<=31||a==169&&b==254||ip.equals("127.0.0.1"))&&!parts[3].equals("255");
    }
    void start()throws IOException{
        if(!local(host)||port<1||port>65535)throw new IOException("Wymagany lokalny adres IPv4 adaptera");
        socket=factory.createSocket();socket.setTcpNoDelay(true);socket.connect(new InetSocketAddress(host,port),6500);
    }
    void send(byte[] b)throws IOException{socket.getOutputStream().write(b);}
    int receive(byte[] b,int wait)throws IOException{socket.setSoTimeout(wait);return socket.getInputStream().read(b);}
    void shut(){try{if(socket!=null)socket.close();}catch(IOException ignored){}}
}

