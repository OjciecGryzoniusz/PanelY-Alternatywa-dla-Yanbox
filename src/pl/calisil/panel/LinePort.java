package pl.calisil.panel;

import java.io.*;
import java.util.concurrent.*;
import java.nio.charset.StandardCharsets;

abstract class LinePort implements Elm.Transport {
    static final ScheduledThreadPoolExecutor TIMER=new ScheduledThreadPoolExecutor(1,r->{Thread t=new Thread(r,"ELM timeout");t.setDaemon(true);return t;});
    static {TIMER.setRemoveOnCancelPolicy(true);}
    volatile boolean closed;
    abstract void start()throws IOException;
    abstract void send(byte[] b)throws IOException;
    abstract int receive(byte[] b,int wait)throws IOException;
    abstract void shut();
    @Override public final void close(){closed=true;try{shut();}catch(RuntimeException ignored){}}
    private void check()throws IOException{if(closed||Thread.currentThread().isInterrupted())throw new IOException("Przerwano połączenie");}
    @Override public final void open()throws IOException{
        check();ScheduledFuture<?> limit=TIMER.schedule(this::close,22,TimeUnit.SECONDS);
        try{start();check();}catch(IOException|RuntimeException ex){close();throw ex;}finally{limit.cancel(false);}
    }
    private final byte[] buffer=new byte[512];
    @Override public final String request(String command,int wait)throws IOException{
        check();
        ScheduledFuture<?> limit=TIMER.schedule(this::close,wait,TimeUnit.MILLISECONDS);
        try{
            long deadline=System.nanoTime()+wait*1000000L;
            send((command+"\r").getBytes(StandardCharsets.US_ASCII));
            StringBuilder reply=new StringBuilder();
            while(reply.length()<65536){
                check();
                int left=(int)((deadline-System.nanoTime())/1000000L);
                if(left<=0)throw new IOException("Przekroczono czas "+command);
                int n=receive(buffer,left);
                if(n<0)throw new EOFException("Rozłączono adapter");
                for(int j=0;j<n;j++){
                    char c=(char)(buffer[j]&255);
                    if(c=='>')return reply.append(c).toString();
                    if(c=='\r'||c=='\n'||c>=32&&c<=126)reply.append(c);
                    else if(c!=0)throw new IOException("Nieprawidłowe dane szeregowe");
                }
            }
            throw new IOException("Przekroczono długość odpowiedzi");
        }catch(IOException e){close();throw e;}finally{limit.cancel(false);}
    }
}

