package pl.calisil.panel;

import java.util.*;
import java.io.*;
import java.util.regex.*;
import static pl.calisil.panel.Frames.*;

/** One worker, one prompt per request. Never repeat a Mode 04 command. */
final class Elm {
    interface Transport extends Closeable {
        void open() throws IOException;
        String request(String command,int timeout) throws IOException;
        void close();
    }
    interface Log {void row(String command,String answer,long ms);}
    static final String[] protocols={"Automatyczny","SAE J1850 PWM","SAE J1850 VPW","ISO 9141-2",
        "ISO 14230 KWP · 5 baud","ISO 14230 KWP · fast","ISO 15765 CAN · 11 bit / 500","ISO 15765 CAN · 29 bit / 500",
        "ISO 15765 CAN · 11 bit / 250","ISO 15765 CAN · 29 bit / 250"};
    final Transport port;final int timeout;final Log log;
    int protocol;String firmware="",name="",vin="",chip="",capabilities="";
    long latency;
    final Map<String,Set<Integer>> byEcu=new LinkedHashMap<>();
    final Set<Integer> supported=new TreeSet<>();
    Elm(Transport t,int timeout,Log l){port=t;this.timeout=timeout;log=l;}
    private String ask(String cmd,int wait) throws IOException{
        long start=System.nanoTime();
        String reply=port.request(cmd,wait);
        latency=(System.nanoTime()-start)/1000000;
        if(reply==null || !reply.trim().endsWith(">") || reply.length()>65536)throw new IOException("Niepełna odpowiedź ELM");
        StringBuilder text=new StringBuilder();
        for(String line:reply.replace(">","").split("[\\r\\n]+")){
            String s=line.trim();if(s.isEmpty()||s.replace(" ","").equalsIgnoreCase(cmd))continue;
            if(text.length()>0)text.append('\n');text.append(s);
        }
        String res=text.toString();
        if(log!=null)log.row(cmd,res,latency);
        if(res.contains("CAN ERROR")||res.contains("BUS ERROR")||res.contains("BUFFER FULL")||res.contains("UNABLE TO CONNECT")||res.contains("BUS INIT: ERROR")||res.contains("STOPPED")||res.contains("DATA ERROR"))
            throw new IOException("ELM · "+res.substring(0,Math.min(96,res.length())));
        return res;
    }
    private boolean config(String command,boolean required) throws IOException{
        boolean ok=ask(command,timeout).equalsIgnoreCase("OK");
        if(!ok && required)throw new IOException("Adapter odrzucił "+command);
        return ok;
    }
    void adapter(int selected) throws IOException{
        if(selected<0||selected>=protocols.length)throw new IOException("Protokół");
        String reset=ask("ATZ",Math.max(5000,timeout));
        config("ATE0",false);config("ATL0",false);config("ATS1",false);
        firmware=ask("ATI",timeout);if(firmware.isEmpty()||firmware.equals("?"))firmware=reset;
        String stn=ask("STI",timeout);
        if(stn.toUpperCase(Locale.ROOT).matches(".*(STN|OBDLINK|OBD SOLUTIONS).*"))chip=stn;
        config("ATH1",true);
        boolean caf=config("ATCAF1",false),fc=config("ATCFC1",false),ad=config("ATAT1",false);
        boolean st=config("ATST"+hex(Math.min(255,Math.max(20,timeout/5))),false);
        capabilities="ATH1 ✓ · CAF "+yn(caf)+" · CFC "+yn(fc)+" · ATAT "+yn(ad)+" · ATST "+yn(st);
        config("ATSP"+selected,true);protocol=selected;
    }
    static String yn(boolean x){return x?"✓":"—";}
    void discover()throws IOException {
        byEcu.clear();supported.clear();vin="";
        String raw=ask("0100",Math.max(18000,timeout));
        name=ask("ATDP",timeout);
        String n=ask("ATDPN",timeout).trim().toUpperCase(Locale.ROOT);
        if(n.matches("A?[1-9]"))protocol=n.charAt(n.length()-1)-'0';
        if(protocol==0 && name.contains("CAN"))protocol=name.contains("29")?7:6;
        for(int base=0;base<=0xe0;base+=32){
            String cmd="01"+hex(base);
            Frames f=base==0?parse(cmd,raw,protocol):read(cmd);
            for(Packet p:f.packets){
                if(p.data.length!=4)continue;
                Set<Integer> block=Frames.supported(base,p.data);
                byEcu.computeIfAbsent(p.ecu,key->new TreeSet<>()).addAll(block);
                supported.addAll(block);
            }
            if(base==0 && byEcu.isEmpty())throw new IOException("Adapter działa, ECU nie odpowiada · "+f.issue());
            if(!supported.contains(base+32))break;
        }
        Map<String,String> ids=read("0902").strings(true);
        for(String v:ids.values())if(Pids.vin(v)){vin=v;break;}
    }
    Frames read(String cmd)throws IOException{
        if(!cmd.matches("01[0-9A-F]{2}|02[0-9A-F]{2}00|03|06[0-9A-F]{2}|07|09[0-9A-F]{2}|0A|1902FF|22[0-9A-F]{4}"))
            throw new IOException("Niedozwolony odczyt");
        return parse(cmd,ask(cmd,timeout),protocol);
    }
    boolean can(){return protocol>=6&&protocol<=9;}
    // Caller holds a one-shot approval and has already archived the fresh scan.
    Frames clearAfterReport(long saved,boolean approved) throws IOException{
        if(!approved||saved<=0)throw new IOException("Brak potwierdzenia lub raportu");
        return parse("04",ask("04",Math.max(timeout,6000)),protocol);
    }
    Double voltage()throws IOException{
        String v=ask("ATRV",timeout).toUpperCase(Locale.ROOT);
        if(!v.matches("[0-9]{1,2}([.][0-9]{1,3})?\\s*V"))return null;
        return Double.valueOf(v.replace("V","").trim());
    }
    // With functional broadcast requests, never guess which safety module answered.
    Frames uds(String header,String request)throws IOException{
        if(!can()||!request.matches("22[0-9A-F]{4}|1902FF"))throw new IOException("Tylko odczyt UDS na CAN");
        if(header.isEmpty())return read(request);
        if((protocol%2==0 && !header.matches("[0-7][A-F0-9]{2}")) ||
           (protocol%2==1 && !header.matches("18DA[0-9A-F]{2}F1")))throw new IOException("Niezgodny adres ECU");
        if(protocol%2!=0)config("ATCP18",true);
        String h=header.length()==8?header.substring(2):header;
        config("ATSH"+h,true);
        try{return read(request);}
        finally{config(protocol%2==0?"ATSH7DF":"ATSHDB33F1",true);}
    }
}

