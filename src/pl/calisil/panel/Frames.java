package pl.calisil.panel;

import java.util.*;
import java.util.regex.*;

/** The transport keeps the ELM prompt. Here a payload begins at the response service byte. */
final class Frames {
    static String hex(int i) {return ""+"0123456789ABCDEF".charAt((i>>4)&15)+"0123456789ABCDEF".charAt(i&15);}
    static String hex(int[] a) {StringBuilder s=new StringBuilder();for(int i:a)s.append(hex(i));return s.toString();}
    static int[] bytes(String s) {
        if(s.isEmpty() || (s.length()&1)!=0 || s.length()>8192) return null;
        int[] a=new int[s.length()/2];
        for(int i=0;i<a.length;i++){
            int h=Character.digit(s.charAt(i*2),16),l=Character.digit(s.charAt(i*2+1),16);
            if(h<0||l<0)return null;
            a[i]=16*h+l;
        }
        return a;
    }
    static int word(int[] a,int i){return a[i]*256+a[i+1];}
    static final class Packet {
        final String ecu;
        final int[] data;
        Packet(String id,int[] a){ecu=id;data=a;}
    }
    final List<Packet> packets=new ArrayList<>();
    final List<String> problems=new ArrayList<>();
    boolean bad;
    void invalid(String msg){bad=true;if(problems.size()<6)problems.add(msg);}
    String issue(){return problems.isEmpty()?"Brak odpowiedzi":String.join(", ",problems);}
    private static final Pattern HEADER=Pattern.compile("^([0-9A-F]{3}|[0-9A-F]{8})\\s+(.+)$");
    private static final class Part {
        int count,seq=1;final int[] data;
        Part(int len){data=new int[len];}
        boolean append(int[] a,int from){
            for(int i=from;i<a.length && count<data.length;i++)data[count++]=a[i];
            return count==data.length;
        }
    }
    static Frames parse(String command,String raw,int protocol) {
        Frames out=new Frames();
        HashMap<String,Part> parts=new HashMap<>();
        boolean legacy=protocol>=1 && protocol<=5;
        int expect=Integer.parseInt(command.substring(0,2),16)+64;
        int numbered=0,stat=0;
        StringBuilder numberedBody=new StringBuilder();
        for(String row:raw.toUpperCase(Locale.ROOT).replace(">","").split("[\\r\\n]+")){
            String line=row.replace("SEARCHING...","").replace("BUS INIT: OK","").trim();
            if(line.isEmpty()||line.replace(" ","").equals(command)) continue;
            if(line.contains("NO DATA")||line.contains("UNABLE TO CONNECT")||line.contains("ERROR")||line.contains("STOPPED")||line.equals("?")||line.startsWith("BUS INIT")){
                out.invalid(line);continue;
            }
            if(line.matches("[0-9A-F]{3}")) {numbered=Integer.parseInt(line,16);continue;}
            if(line.matches("^[0-9A-F]:.*")){
                if(Character.digit(line.charAt(0),16)!=(stat++&15))out.invalid("Błąd numeracji ELM");
                numberedBody.append(line.substring(2).replace(" ",""));continue;
            }
            Matcher m=HEADER.matcher(line);
            String id="OBD",s=line.replace(" ","");
            boolean can=false;
            if(!legacy && m.matches() && !m.group(1).startsWith("41") && !(m.group(1).length()==8 && m.group(1).compareTo("1FFFFFFF")>0)) {
                id=m.group(1); s=m.group(2).replace(" ","");can=true;
            } else if(!legacy && s.length()>7 && s.length()%2==1) {
                id=s.substring(0,3);s=s.substring(3);can=true;
            } else if(!legacy && s.length()>10 && (s.startsWith("18DA")||s.startsWith("18DB")||
                    ((protocol==7||protocol==9)&&s.substring(0,8).compareTo("1FFFFFFF")<=0))) {
                id=s.substring(0,8);s=s.substring(8);can=true;
            }
            if(can && id.length()==3 && id.compareTo("7FF")>0){out.invalid("Nagłówek CAN");continue;}
            int[] a=bytes(s);
            if(a==null){out.invalid("Niepełne dane HEX");continue;}
            if(!can && (legacy || protocol==0) && a.length>=5 && a[0]!=expect && a[0]!=127 &&
                    (a[3]==expect || a[3]==127)){
                id=hex(a[2]);
                int end=a.length-1; // ELM with ATH1 includes the checksum on ISO/KWP/J1850
                int len=(a[0]&63);
                if((a[0]&128)!=0 && len>0 && (protocol==4||protocol==5)){
                    if(a.length-3==len)end=a.length;
                    else if(a.length-4!=len){out.invalid("Długość KWP");continue;}
                }
                if((protocol>=3 && protocol<=5) && end==a.length-1){
                    int sum=0;for(int j=0;j<end;j++)sum+=a[j];
                    if((sum&255)!=a[end]){out.invalid("Suma kontrolna");continue;}
                }
                a=Arrays.copyOfRange(a,3,end);
            } else if(can && a[0]!=expect && a[0]!=127) {
                int type=a[0]>>4;
                if(type==0){
                    if(a[0]<1||a[0]>7||a.length<=a[0]){out.invalid("Niepełna ramka CAN");continue;}
                    a=Arrays.copyOfRange(a,1,1+a[0]);
                }else if(type==1){
                    if(a.length!=8){out.invalid("Niepełny początek ISO-TP");continue;}
                    int len=word(a,0)&4095;
                    if(len<=7){out.invalid("Długość ISO-TP");continue;}
                    Part p=new Part(len);
                    if(parts.put(id,p)!=null)out.invalid("Przerwana ramka ISO-TP");
                    p.append(a,2);continue;
                }else if(type==2){
                    Part p=parts.get(id);
                    if(p==null || a.length<2 || a.length>8 || (a[0]&15)!=(p.seq++&15) ||
                            (a.length<8&&p.count+a.length-1<p.data.length)){
                        parts.remove(id);out.invalid("Kolejność ISO-TP");continue;
                    }
                    if(!p.append(a,1))continue;
                    parts.remove(id);a=p.data;
                }else{out.invalid("Nieznany typ ramki");continue;}
            }
            out.accept(command,expect,id,a);
        }
        if(!parts.isEmpty())out.invalid("Brak końca ISO-TP");
        if(numberedBody.length()>0){
            int[] a=bytes(numberedBody.toString());
            if(a==null||numbered<1||a.length<numbered||stat<1)out.invalid("Ramki ELM bez długości");
            else if(!out.bad)out.accept(command,expect,"OBD",Arrays.copyOf(a,numbered));
        }
        return out;
    }
    private void accept(String cmd,int expect,String id,int[] a){
        if(a.length>=3 && a[0]==127){invalid(id+" · NRC "+hex(a[2]));return;}
        if(a.length==0 || a[0]!=expect){invalid("Niezgodna usługa");return;}
        int skip=1;
        switch(expect){
            case 65:case 70:case 73:case 89:skip=2;break;
            case 66:case 98:skip=3;break;
        }
        if(a.length<skip || cmd.length()<2*skip){invalid("Niepełna odpowiedź");return;}
        for(int i=1;i<skip;i++)if(!hex(a[i]).equals(cmd.substring(i*2,i*2+2))){invalid("Odpowiedź na inne zapytanie");return;}
        if(a.length==skip && expect!=68 && expect!=67 && expect!=71 && expect!=74){invalid("Brak danych");return;}
        packets.add(new Packet(id,Arrays.copyOfRange(a,skip,a.length)));
    }
    static Set<Integer> supported(int base,int[] a){
        Set<Integer> set=new TreeSet<>();
        if(a.length!=4)return set;
        for(int j=0;j<32;j++)if((a[j/8]&(128>>(j%8)))!=0)set.add(base+j+1);
        return set;
    }
    static String ascii(int[] a,int from){
        StringBuilder b=new StringBuilder();
        for(int i=from;i<a.length;i++)if(a[i]!=0 && a[i]!=255){
            if(a[i]<32||a[i]>126)return "";
            b.append((char)a[i]);
        }
        return b.toString().trim();
    }
    Map<String,String> strings(boolean indexed){
        Map<String,String> result=new LinkedHashMap<>();
        Map<String,Integer> next=new HashMap<>();
        Set<String> corrupt=new HashSet<>();
        for(Packet p:packets){
            if(p.data.length==0)continue;
            int seq=p.data[0];
            if(indexed && seq!=next.getOrDefault(p.ecu,1))corrupt.add(p.ecu);
            next.put(p.ecu,seq+1);
            result.put(p.ecu,result.getOrDefault(p.ecu,"")+ascii(p.data,indexed?1:0));
        }
        for(String key:corrupt)result.remove(key);
        return result;
    }
}

