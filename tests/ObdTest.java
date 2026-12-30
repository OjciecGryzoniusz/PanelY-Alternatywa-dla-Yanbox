package pl.calisil.panel;
import java.util.*;
import java.io.*;
import javax.net.SocketFactory;
import static pl.calisil.panel.Frames.*;
public class ObdTest{
    static int n;
    static void yes(boolean v){if(!v)throw new AssertionError("case "+(n+1));n++;}
    static void val(String id,String h,double v){Double x=Pids.all.get(id).decode(bytes(h));yes(x!=null && Math.abs(x-v)<.00001);}
    public static void main(String[] args)throws Exception{
        val("0C","1AF8",1726);val("0D","5A",90);val("05","78",80);val("06","90",12.5);
        val("07","7C",-3.125);val("10","03E8",10);val("32","FFF0",-4);val("42","36B0",14);
        val("44","8000",1);val("34i","81008000",0);val("3C","0FA0",360);val("5E","0064",5);
        yes(Pids.decode("010C",new int[]{128}).isEmpty());yes(Pids.decode("0114",bytes("80FF")).size()==1);
        yes(Pids.decode("017C",bytes("000111223344556677")).isEmpty());
        yes(parse("010C","7E8 04 41 0C 0F A0 00 00 00\r7E9 04 41 0C 1A F8>",6).packets.size()==2);
        yes(parse("010C","18 DA F1 10 04 41 0C 1A F8",7).packets.get(0).ecu.equals("18DAF110"));
        yes(parse("010C","7E804410C1AF8",6).packets.size()==1);
        yes(parse("010D","48 6B 10 41 0D 32 43",3).packets.size()==1);
        yes(parse("010D","48 6B 10 41 0D 32 00",3).bad);
        yes(parse("010C","7E8 04 41 0C 1A",6).bad);
        yes(parse("010C","7E8 04 41 0D 1A F8",6).bad);
        yes(parse("010C","NO DATA",6).packets.isEmpty());
        yes(parse("010C","7E8 03 7F 01 12",6).issue().contains("NRC"));
        yes(parse("0902","7E8 10 14 49 02 01 54 45 53\r7E8 22 00 00 00",6).bad);
        yes(parse("0902","00A\r0: 49 02 01 54 45 53\r1: 54 41 42 43",0).strings(true).get("OBD").equals("TESTABC"));
        yes(parse("010D","7E8 03 41 0D XX",6).bad);
        yes(parse("010D","7E8 03 41 0D 00",6).packets.get(0).data[0]==0);
        yes(Faults.code(1,19).equals("P0113"));yes(Faults.code(64,0).equals("C0000"));yes(Faults.code(128,0).equals("B0000"));yes(Faults.code(192,0).equals("U0000"));
        try{Faults.read(bytes("020113"),true);throw new AssertionError();}catch(IllegalArgumentException ok){n++;}
        yes(!Pids.readable("04"));yes(!Pids.readable("22FFFF\r04"));yes(Pids.readable("22F190"));
        yes(!TcpObd.local("8.8.8.8"));yes(TcpObd.local("192.168.0.10"));
        Poller poll=new Poller(Pids.all,new TreeSet<>(Arrays.asList(12,13,5,11,51)),Arrays.asList("0C","0D","BOOST"),true);
        yes(poll.fast.size()==4);yes(poll.fast.contains("0133"));yes(poll.next(0).equals("010B"));poll.missed("010C",20);
        for(int i=0;i<30;i++)yes(!poll.next(1000).equals("010C"));
        boolean seen=false;for(int i=0;i<10;i++)seen|=poll.next(20000).equals("010C");yes(seen);
        yes(new Poller(Pids.all,Collections.emptySet(),Arrays.asList("0D"),false).next(0)==null);
        Trip trip=new Trip();Map<String,Double> values=new HashMap<>();
        values.put("0D",60.);values.put("5E",6.);values.put("2F",50.);
        trip.values(0,values,40,14.7,745);
        Map<String,Double> result=trip.values(6000,values,40,14.7,745);
        yes(Math.abs(result.get("AVG")-10)<.01);yes(Math.abs(result.get("RANGE")-200)<.01);
        values.remove("0D");yes(!trip.values(7000,values,40,14.7,745).containsKey("NOW"));
        int port=Integer.parseInt(args[0]);List<String> cmds=new ArrayList<>();
        for(int run=0;run<3;run++){
            TcpObd t=new TcpObd("127.0.0.1",port,SocketFactory.getDefault());
            t.open();Elm e=new Elm(t,run==2?250:1800,(cmd,response,ms)->cmds.add(cmd));
            e.adapter(0);e.discover();yes(e.vin.equals("TESTCAR00FXZ12345"));yes(e.byEcu.size()==2);
            yes(e.supported.contains(12)&&e.supported.contains(94)&&!e.supported.contains(0x5D));yes(e.can());
            yes(e.read("010C").packets.size()==2);yes(e.voltage()==13.9);
            yes(new Diagnostics(e).info().contains("TEST-ID"));yes(new Diagnostics(e).monitors().contains("99"));
            yes(new Diagnostics(e).module("7E0",true).contains("123456"));yes(cmds.contains("ATSH7DF"));
            Diagnostics scan=new Diagnostics(e);String doc=scan.scan();yes(scan.stored&&scan.complete&&scan.codes==4);
            yes(doc.contains("P0113")&&doc.contains("P0401")&&doc.contains("P0302")&&doc.contains("P0420")&&doc.contains("Płyn chłodzący"));
            yes(!scan.stopped());yes(!cmds.contains("04"));
            try{e.clearAfterReport(0,true);throw new AssertionError();}catch(IOException ok){n++;}
            try{e.read("04");throw new AssertionError();}catch(IOException ok){n++;}
            try{e.read("22FFFD");throw new AssertionError();}catch(IOException ok){yes(ok.getMessage().contains("CAN ERROR"));}
            if(run>0)try{e.read(run==1?"22FFFF":"22FFFE");throw new AssertionError();}catch(IOException ok){yes(t.closed);}
            t.close();
        }
        yes(cmds.get(0).equals("ATZ"));yes(!cmds.contains("04"));
        System.out.println("OK · "+n+" OBD, "+Pids.all.size()+" fields");
    }
}

