package pl.calisil.panel;
import java.util.*;
import static pl.calisil.panel.Frames.*;
public class MoreObdTest{
    static int n;
    static void yes(boolean v){if(!v)throw new AssertionError("extra "+(n+1));n++;}
    public static void main(String[] args)throws Exception{
        for(Pids.Def d:Pids.all.values()){
            if(d.size==0)continue;
            yes(d.decode(new int[d.off+d.size-1])==null);
            int[] bytes=new int[d.off+d.size];bytes[0]=255;
            yes(d.decode(bytes)!=null);
            if(d.bit>=0){bytes[0]=0;yes(d.decode(bytes)==null);}
        }
        yes(Pids.all.get("4F.3").decode(bytes("01020307"))==70.);
        yes(Pids.all.get("7F").decode(bytes("0100000E10"))==3600.);
        yes(Pids.all.get("A5").decode(bytes("0180"))==64.);
        yes(Pids.all.get("A5").decode(bytes("0080"))==null);
        yes(Pids.all.get("A6").decode(bytes("0012D687"))>123456);
        yes(Diagnostics.format("51",new int[]{5}).contains("LPG"));
        yes(Diagnostics.format("02",bytes("0113")).contains("P0113"));
        yes(parse("010D","410 03 41 0D 7F",6).packets.get(0).ecu.equals("410"));
        Frames two=parse("0902","7E8 10 0A 49 02 01 31 32 33\r7E9 10 0A 49 02 01 41 42 43\r7E8 21 34 35 36 37\r7E9 21 44 45 46 47",6);
        yes(two.strings(true).get("7E8").equals("1234567"));yes(two.strings(true).get("7E9").equals("ABCDEFG"));
        yes(parse("010D","83 F1 10 41 0D 32 04",5).packets.size()==1);
        yes(parse("010D","83 F1 10 41 0D 32 03",4).bad);
        yes(parse("010C","7E8 04 41 0C FF FF",6).packets.size()==1);
        yes(parse("010D","7E8 03 41 0C 00",6).bad);
        yes(parse("010D","7E8 00 41 0D 00",6).bad);
        yes(parse("010D","7E8 03 41 0D 00",6).packets.get(0).data[0]==0);
        yes(parse("010D","7E8 03 41 0D",6).bad);
        yes(parse("010D","41 0D",6).bad);
        yes(parse("1902FF","7E8 07 59 02 0F 01 02 03 08",6).packets.get(0).data.length==5);
        yes(Faults.uds(bytes("0F01020308")).get(0).contains("potwierdzony"));
        yes(Faults.read(bytes("011303020000"),false).size()==2);
        yes(!Pids.vin("I234567890ABCDEFG"));yes(!Pids.vin("00000000000000000"));
        Trip t=new Trip();Map<String,Double> values=new HashMap<>();
        values.put("0B",98.);values.put("33",100.);values.put("10",14.7);values.put("24",1.);
        values.put("0D",30.);values.put("62",50.);values.put("63",200.);values.put("0C",2000.);
        Map<String,Double> result=t.values(0,values,0,14.7,750);
        yes(Math.abs(result.get("RATE")-4.8)<.001);yes(result.get("AFR")==14.7);
        yes(result.get("BOOST")==-2);yes(result.get("TORQUE")==100);
        yes(Math.abs(result.get("KW")-20.944)<.01);yes(!result.containsKey("RANGE"));
        yes(!t.values(11000,values,0,0,0).containsKey("RATE"));
        yes(!t.values(25000,values,0,0,0).containsKey("TRIP"));
        for(String bad:new String[]{"04","14FFFF","220FFF 04","22FE1","2E1234","2701","3101","01FF\r","3E00","ATSH7E0"})
            yes(!Pids.readable(bad));
        // A separate stationary fixture. No serial device is ever opened.
        class Parked implements Elm.Transport {
            int cleared;boolean stopped,valid=true,partial;
            public void open(){}public void close(){}
            public String request(String cmd,int timeout){
                switch(cmd){
                    case "0101":return "7E8 06 41 01 81 07 E5 00>";
                    case "03":return "7E8 04 43 01 01 13>";
                    case "07":case "0A":return "NO DATA>";
                    case "020200":return partial?"7E8 06 42 02 00 01 13>":"NO DATA>";
                    case "010C":return stopped?"7E8 04 41 0C 00 00>":"7E8 04 41 0C 0F A0>";
                    case "010D":return valid?"7E8 03 41 0D 00>":"NO DATA>";
                    case "04":cleared++;return "7E8 01 44>";
                    default:return "NO DATA>";
                }
            }
        }
        Parked parked=new Parked();
        Elm emu=new Elm(parked,1000,null);emu.protocol=6;
        Diagnostics scan=new Diagnostics(emu);scan.scan();
        yes(parked.cleared==0&&scan.complete);
        yes(scan.erase(12,()->true).contains("Pominięto")&&parked.cleared==0);
        parked.stopped=true;parked.valid=false;
        yes(scan.erase(12,()->true).contains("Pominięto")&&parked.cleared==0);
        parked.valid=true;
        yes(scan.erase(0,()->true).contains("Pominięto")&&parked.cleared==0);
        yes(scan.erase(12,()->false).contains("Pominięto")&&parked.cleared==0);
        java.util.concurrent.atomic.AtomicInteger hits=new java.util.concurrent.atomic.AtomicInteger();
        yes(scan.erase(12,()->hits.incrementAndGet()<2).contains("Pominięto")&&parked.cleared==0);
        yes(scan.erase(12,()->true).contains("44")&&parked.cleared==1);
        yes(scan.erase(12,()->true).contains("Pominięto")&&parked.cleared==1);
        parked.partial=true;scan=new Diagnostics(emu);scan.scan();
        yes(scan.erase(13,()->true).contains("Pominięto")&&parked.cleared==1);
        System.out.println("OK · "+n+" extra OBD checks");
    }
}
