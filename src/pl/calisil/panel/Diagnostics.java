package pl.calisil.panel;

import java.io.IOException;
import java.util.*;
import static pl.calisil.panel.Frames.*;

/** Read operations only. Erasure is a different route, gated in ObdService. */
final class Diagnostics {
    final Elm elm;final StringBuilder out=new StringBuilder();
    boolean stored,complete=true,erasable; int codes;
    Diagnostics(Elm elm){this.elm=elm;}
    void line(String s){out.append(s).append('\n');}
    String scan() throws IOException{
        line("Protokół · "+elm.name+"  "+elm.vin);
        Frames status=elm.read("0101");
        for(Packet p:status.packets)line(p.ecu+" · "+Pids.readiness(p.data,true));
        if(status.bad||status.packets.isEmpty()||status.packets.stream().anyMatch(p->p.data.length<4))complete=false;
        if(status.packets.isEmpty())line("MIL · "+status.issue());
        for(String mode:new String[]{"03","07","0A"}){
            String kind=mode.equals("03")?"Zapisane":mode.equals("07")?"Oczekujące":"Permanentne";
            Frames f=elm.read(mode);
            line("\n"+kind+"  ·  "+mode);
            if(f.packets.isEmpty()||f.bad){
                line("Niepełny odczyt · "+f.issue());
                if(mode.equals("03")||!f.packets.isEmpty()||!f.issue().equals("NO DATA"))complete=false;
            }
            for(Packet p:f.packets){
                try{
                    List<String> list=Faults.read(p.data,elm.can() || (elm.protocol==0 && p.data.length%2==1));
                    if(mode.equals("03"))stored=true;
                    if(!mode.equals("0A")&&!list.isEmpty())erasable=true;
                    if(list.isEmpty())line(p.ecu+" · brak kodów w odpowiedzi");
                    for(String item:list){line(p.ecu+" · "+item);codes++;}
                }catch(IllegalArgumentException ex){complete=false;line(p.ecu+" · "+ex.getMessage());}
            }
        }
        line("\nFreeze Frame · ramka 0");
        Frames trigger=elm.read("020200");
        if(trigger.bad&&!trigger.issue().equals("NO DATA"))complete=false;
        Set<String> valid=new HashSet<>();
        for(Packet p:trigger.packets)if(p.data.length>=2 && word(p.data,0)!=0){
            valid.add(p.ecu);String code=Faults.code(p.data[0],p.data[1]);
            line(p.ecu+" · "+code+" · "+Faults.describe(code));
        }
        if(valid.isEmpty())line("Brak dostępnej ramki"+(trigger.bad?" · "+trigger.issue():""));
        else {
            Set<Integer> readable=new TreeSet<>();
            for(int offset=0;offset<=224;offset+=32){
                Frames mask=elm.read("02"+hex(offset)+"00");
                for(Packet p:mask.packets)if(valid.contains(p.ecu))readable.addAll(supported(offset,p.data));
                if(!readable.contains(offset+32))break;
            }
            if(readable.isEmpty()){
                for(int pid:new int[]{3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,0x33,0x42,0x44})
                    if(elm.supported.contains(pid))readable.add(pid);
            }
            for(int pid:readable){
                if(pid%32==0||pid==2)continue;
                Frames f=elm.read("02"+hex(pid)+"00");
                if(f.bad||f.packets.isEmpty()){
                    line("Ramka 0 · "+hex(pid)+" · "+f.issue());complete=false;
                }
                for(Packet p:f.packets)if(valid.contains(p.ecu))line(p.ecu+"  "+format(hex(pid),p.data));
            }
        }
        return out.toString();
    }
    String erase(long saved,java.util.function.BooleanSupplier valid) throws IOException {
        if(saved<=0||!complete||!stored||!erasable)return "Pominięto · brak raportu, pełnego skanu lub kodów do skasowania.";
        if(!valid.getAsBoolean()||!stopped()||!valid.getAsBoolean())return "Pominięto · wymagane potwierdzenie, widoczny Panel, zerowa prędkość i wyłączony silnik potwierdzone przez ECU.";
        erasable=false;
        Frames ack=elm.clearAfterReport(saved,true);
        return ack.bad||ack.packets.isEmpty()?"Nie potwierdzono operacji · "+ack.issue():"Otrzymano 44. Wykonaj ponowny skan.";
    }
    boolean stopped() throws IOException {
        for(String cmd:new String[]{"010D","010C"}){
            Frames f=elm.read(cmd);
            if(f.bad||f.packets.isEmpty())return false;
            for(Packet p:f.packets){
                Double value=Pids.decode(cmd,p.data).get(cmd.substring(2));
                if(value==null || value!=0)return false;
            }
        }
        return true;
    }
    static String format(String id,int[] d){
        if(id.equals("51")&&d.length>=1)return "Paliwo według sterownika · "+Pids.fuel(d[0]);
        if(id.equals("02")&&d.length>=2){
            if(word(d,0)==0)return "Brak kodu inicjującego Freeze Frame";
            String key=Faults.code(d[0],d[1]);return key+" · "+Faults.describe(key);
        }
        if(id.equals("1E")&&d.length>=1)return "Pobór mocy PTO · "+((d[0]&1)==1?"aktywny":"nieaktywny");
        if(id.equals("12")&&d.length>=1)return "Powietrze wtórne · "+(d[0]==1?"przed katalizatorem":d[0]==2?"za katalizatorem":d[0]==4?"wyłączone":d[0]==8?"aktywne do diagnostyki":hex(d));
        if(id.equals("03"))return Pids.status(d);
        if(id.equals("01")||id.equals("41"))return Pids.readiness(d,id.equals("01"));
        List<String> rows=new ArrayList<>();
        for(Map.Entry<String,Double> v:Pids.decode("01"+id,d).entrySet()){
            Pids.Def def=Pids.all.get(v.getKey());rows.add(def.name+" "+Pids.fmt(v.getValue())+" "+def.unit);
        }
        return rows.isEmpty()?"PID "+id+" · HEX "+hex(d):String.join(" · ",rows);
    }
    String info()throws IOException {
        line("Adapter · "+elm.firmware+" "+elm.chip+"\n"+elm.name);
        for(Map.Entry<String,Set<Integer>> e:elm.byEcu.entrySet()){
            List<String> ids=new ArrayList<>();for(int i:e.getValue())if(i%32!=0)ids.add(hex(i));
            line("\nECU "+e.getKey()+" · tryb 01\n"+String.join(" ",ids));
        }
        for(String cmd:new String[]{"0902","0904","0906","090A","0908","090B"}){
            Frames f=elm.read(cmd);
            line("\n"+cmd+" · "+(cmd.endsWith("02")?"VIN":cmd.endsWith("04")?"Identyfikator kalibracji":
                    cmd.endsWith("06")?"CVN":cmd.endsWith("0A")?"Nazwa sterownika":"Statystyki monitorów"));
            if(f.packets.isEmpty())line(f.issue());
            if(cmd.endsWith("02")||cmd.endsWith("04")||cmd.endsWith("0A")){
                for(Map.Entry<String,String> s:f.strings(true).entrySet())line(s.getKey()+" · "+s.getValue());
            }else for(Packet p:f.packets)line(p.ecu+" · "+hex(p.data));
        }
        return out.toString();
    }
    String readiness()throws IOException{
        for(String id:new String[]{"01","41","03","21","30","31","4D","4E","42","51","7A","7B","7C"}){
            if(!elm.supported.contains(Integer.parseInt(id,16)))continue;
            Frames f=elm.read("01"+id);
            if(f.packets.isEmpty())line(id+" · "+f.issue());
            for(Packet p:f.packets)line(p.ecu+" · "+format(id,p.data)+"\n");
        }
        return out.length()==0?"Brak obsługiwanych monitorów":out.toString();
    }
    String monitors()throws IOException{
        if(!elm.can())return "Dekoder Mode 06 wymaga wariantu CAN.";
        TreeSet<Integer> mids=new TreeSet<>();
        for(int base=0;base<=224;base+=32){
            Frames f=elm.read("06"+hex(base));
            for(Packet p:f.packets)mids.addAll(supported(base,p.data));
            if(!mids.contains(base+32))break;
        }
        for(int mid:mids)if(mid%32!=0){
            Frames f=elm.read("06"+hex(mid));
            if(f.packets.isEmpty())line("MID "+hex(mid)+" · "+f.issue());
            for(Packet p:f.packets){
                int[] d=p.data;
                for(int i=0;i<d.length;i+=9){
                    if(i+7>=d.length||i>0&&d[i-1]!=mid){line(p.ecu+" · HEX "+hex(d));break;}
                    line(p.ecu+" · MID "+hex(mid)+" · TID "+hex(d[i])+" · skala "+hex(d[i+1])+
                        "\nSurowe · "+word(d,i+2)+"   min "+word(d,i+4)+"   maks "+word(d,i+6));
                }
            }
        }
        return out.length()==0?"Brak dostępnych testów Mode 06":out.toString();
    }
    String module(String header,boolean faults)throws IOException{
        String[] ids=faults?new String[]{"1902FF"}:new String[]{"22F190","22F187","22F189","22F18C"};
        for(String id:ids){
            Frames f=elm.uds(header,id);
            if(f.packets.isEmpty())line(id+" · "+f.issue());
            for(Packet p:f.packets){
                line(p.ecu+" · "+id);
                if(faults){
                    try{List<String> items=Faults.uds(p.data);line(items.isEmpty()?"Brak kodów w odpowiedzi":String.join("\n",items));}
                    catch(IllegalArgumentException e){line(e.getMessage());}
                }else{String s=ascii(p.data,0);line(s.isEmpty()?hex(p.data):s);}
            }
        }
        return out.toString();
    }
}
