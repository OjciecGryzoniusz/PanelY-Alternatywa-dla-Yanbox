package pl.calisil.panel;

import java.util.*;
import static pl.calisil.panel.Frames.*;

/** Numeric fields have explicit offsets and widths. No implicit zero padding. */
final class Pids {
    static final class Def {
        final String id,cmd,name,unit;
        final int off,size,bit;final double factor,bias;final boolean signed;
        Def(String key,String request,String label,String u,int offset,int width,double scale,double add,boolean sign,int flag){
            id=key;cmd=request;name=label;unit=u;off=offset;size=width;factor=scale;bias=add;signed=sign;bit=flag;
        }
        Double decode(int[] a){
            if(size==0||a.length<off+size||bit>=0 && (a[0]&(1<<bit))==0)return null;
            if(cmd.matches("011[4-9A-B]") && off==1 && a[1]==255)return null;
            long x=signed && a[off]>=128?-1:0;
            for(int i=off;i<off+size;i++)x=x*256+a[i];
            double v=x*factor+bias;
            return Double.isFinite(v)?v:null;
        }
    }
    static final Map<String,Def> all=new LinkedHashMap<>();
    static final Map<String,List<Def>> fields=new LinkedHashMap<>();
    private static void add(Def d){
        all.put(d.id,d);
        if(d.size>0)fields.computeIfAbsent(d.cmd,s->new ArrayList<>()).add(d);
    }
    private static void put(int p,String sub,String n,String u,int pos,int count,double scale,double delta,int flag){
        add(new Def(hex(p)+sub,"01"+hex(p),n,u,pos,Math.abs(count),scale,delta,count<0,flag));
    }
    private static void p(int pid,String name,String unit,int n,double k,double b){put(pid,"",name,unit,0,n,k,b,-1);}
    private static void calc(String id,String name,String unit){add(new Def(id,id,name,unit,0,0,1,0,false,-1));}
    private static void pct(int p,String n){p(p,n,"%",1,100./255,0);}
    static {
        pct(4,"Obciążenie silnika");p(5,"Płyn chłodzący","°C",1,1,-40);
        for(int i=0;i<4;i++)p(6+i,(i%2==0?"STFT":"LTFT")+" · B"+(i/2+1),"%",1,100./128,-100);
        p(10,"Ciśnienie paliwa","kPa",1,3,0);p(11,"Ciśnienie MAP","kPa",1,1,0);
        p(12,"Obroty","obr./min",2,.25,0);p(13,"Prędkość","km/h",1,1,0);
        p(14,"Wyprzedzenie zapłonu","°",1,.5,-64);p(15,"Dolot IAT","°C",1,1,-40);
        p(16,"Przepływ MAF","g/s",2,.01,0);pct(17,"Przepustnica");
        for(int i=0;i<8;i++){
            String s="Sonda "+(i+1);
            p(20+i,s+" · napięcie","V",1,.005,0);
            put(20+i,"t",s+" · korekta","%",1,1,100./128,-100,-1);
            p(36+i,s+" · λ (V)","λ",2,1./32768,0);
            put(36+i,"v",s+" · szerokopasmowa","V",2,2,1./8192,0,-1);
            p(52+i,s+" · λ (mA)","λ",2,1./32768,0);
            put(52+i,"i",s+" · prąd","mA",2,2,1./256,-128,-1);
        }
        p(0x1f,"Czas pracy silnika","s",2,1,0);p(0x21,"Dystans z MIL","km",2,1,0);
        p(0x22,"Ciśnienie szyny względem MAP","kPa",2,.079,0);p(0x23,"Ciśnienie szyny","kPa",2,10,0);
        pct(0x2c,"Wysterowanie EGR");p(0x2d,"Odchyłka EGR","%",1,100./128,-100);
        pct(0x2e,"Zawór EVAP");pct(0x2f,"Poziom paliwa");
        p(0x30,"Rozgrzania od skasowania DTC","cykli",1,1,0);p(0x31,"Od skasowania DTC","km",2,1,0);
        p(0x32,"Ciśnienie EVAP","Pa",-2,.25,0);p(0x33,"Atmosfera","kPa",1,1,0);
        for(int i=0;i<4;i++)p(60+i,"Katalizator B"+(1+i%2)+"S"+(1+i/2),"°C",2,.1,-40);
        p(0x42,"Zasilanie ECU","V",2,.001,0);p(0x43,"Obciążenie bezwzględne","%",2,100./255,0);
        p(0x44,"Zadana lambda","λ",2,1./32768,0);
        pct(0x45,"Przepustnica względna");p(0x46,"Otoczenie","°C",1,1,-40);
        String[] n={"Przepustnica B","Przepustnica C","Pedał gazu D","Pedał gazu E","Pedał gazu F","Sterowanie przepustnicą"};
        for(int i=0;i<n.length;i++)pct(0x47+i,n[i]);
        p(0x4d,"Czas pracy z MIL","min",2,1,0);p(0x4e,"Czas od skasowania DTC","min",2,1,0);
        put(0x4f,".0","Maksymalna lambda","λ",0,1,1,0,-1);
        put(0x4f,".1","Maksymalne napięcie sondy","V",1,1,1,0,-1);
        put(0x4f,".2","Maksymalny prąd sondy","mA",2,1,1,0,-1);
        put(0x4f,".3","Maksymalne ciśnienie MAP","kPa",3,1,10,0,-1);
        p(0x50,"Maksymalny MAF","g/s",1,10,0);
        pct(0x52,"Etanol");p(0x53,"Ciśnienie bezwzględne EVAP","kPa",2,.005,0);p(0x54,"Ciśnienie par EVAP","Pa",-2,1,0);
        for(int i=0;i<4;i++)for(int j=0;j<2;j++)
            put(0x55+i,j==0?"":"b",(i%2==0?"STFT":"LTFT")+" wtórna · B"+(1+i/2+j*2),"%",j,1,100./128,-100,-1);
        p(0x59,"Szyna bezwzględna","kPa",2,10,0);
        pct(0x5a,"Względne położenie gazu");pct(0x5b,"Kondycja akumulatora HV");
        p(0x5c,"Olej silnikowy","°C",1,1,-40);p(0x5d,"Kąt wtrysku","°",2,1./128,-210);
        p(0x5e,"Zużycie paliwa ECU","l/h",2,.05,0);
        p(0x61,"Żądany moment","%",1,1,-125);p(0x62,"Rzeczywisty moment","%",1,1,-125);p(0x63,"Moment odniesienia","Nm",2,1,0);
        for(int i=0;i<5;i++)put(0x64,"."+i,"Moment · punkt "+i,"%",i,1,1,-125,-1);
        for(int j=0;j<2;j++){
            put(0x66,"."+j,"MAF "+(j+1),"g/s",1+j*2,2,1./32,0,j);
            put(0x67,"."+j,"Płyn "+(j+1),"°C",1+j,1,1,-40,j);
            put(0x68,"."+j,"Dolot "+(j+1),"°C",1+j,1,1,-40,j);
            for(int k=0;k<4;k++)put(0x78+j,"."+k,"Spaliny B"+(j+1)+"S"+(k+1),"°C",1+2*k,2,.1,-40,k);
        }
        for(int i=0;i<4;i++)put(0x7c,"."+i,"Temperatura DPF "+(i+1),"°C",1+2*i,2,.1,-40,i);
        put(0x7f,"","Rozszerzony czas pracy silnika","s",1,4,1,0,0);
        p(0x84,"Powierzchnia kolektora","°C",1,1,-40);pct(0x8d,"Przepustnica G");
        p(0x8e,"Moment tarcia","%",1,1,-125);p(0xa2,"Dawka na cylinder","mg/suw",2,1./32,0);
        put(0xa4,"","Przełożenie skrzyni","",2,2,.001,0,1);put(0xa5,"","Zadana dawka płynu SCR","%",1,1,.5,0,0);p(0xa6,"Przebieg","km",4,.1,0);
        calc("ATRV","Napięcie adaptera","V");
        calc("BOOST","Doładowanie netto","kPa");calc("AFR","AFR","");calc("RATE","Spalanie z MAF","l/h");
        calc("NOW","Spalanie chwilowe","l/100 km");calc("AVG","Średnie spalanie","l/100 km");
        calc("RANGE","Zasięg","km");calc("TRIP","Dystans sesji","km");calc("USED","Zużyte paliwo","l");
        calc("TORQUE","Moment","Nm");calc("KW","Moc silnika","kW");
    }
    static Map<String,Double> decode(String cmd,int[] a){
        Map<String,Double> out=new LinkedHashMap<>();
        List<Def> l=fields.get(cmd);if(l==null)return out;
        for(Def d:l){Double v=d.decode(a);if(v!=null)out.put(d.id,v);}
        return out;
    }
    static String fmt(double v){
        return java.math.BigDecimal.valueOf(v).setScale(3,java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
    static String fuel(int n){
        String[] types={"Brak informacji","Benzyna","Metanol","Etanol","Olej napędowy","LPG","CNG","Propan","Elektryczny",
            "Dwupaliwowy · benzyna","Dwupaliwowy · metanol","Dwupaliwowy · etanol","Dwupaliwowy · LPG","Dwupaliwowy · CNG",
            "Dwupaliwowy · propan","Dwupaliwowy · prąd","Dwupaliwowy · prąd i paliwo","Hybryda benzynowa","Hybryda na etanol",
            "Hybryda wysokoprężna","Hybryda elektryczna","Hybryda elektryczna i spalinowa","Hybryda z odzyskiem","Dwupaliwowy · diesel"};
        return n>=0&&n<types.length?types[n]:"Identyfikator "+hex(n);
    }
    static String status(int[] d){
        String[] states={"","Pętla otwarta · zimny silnik","Pętla zamknięta","","Pętla otwarta · obciążenie lub hamowanie"};
        List<String> s=new ArrayList<>();
        for(int i=0;i<Math.min(d.length,2);i++){
            int b=d[i];if(b!=0)s.add("Układ "+(i+1)+" · "+(b==8?"Pętla otwarta · usterka":b==16?"Pętla zamknięta · usterka":b<5&&b!=3?states[b]:hex(b)));
        }
        return s.isEmpty()?"Brak aktywnego układu":String.join("\n",s);
    }
    static String readiness(int[] a,boolean sinceClear){
        if(a.length<4)return "Niepełny status";
        StringBuilder s=new StringBuilder(sinceClear?"MIL "+((a[0]&128)!=0?"włączona":"wyłączona")+" · liczba DTC "+(a[0]&127):"Bieżący cykl");
        String[] cont={"Wypadanie zapłonów","Układ paliwowy","Podzespoły"};
        String[] tests=(a[1]&8)==0 ? new String[]{"Katalizator","Grzanie katalizatora","EVAP","Powietrze wtórne","Klimatyzacja","Sondy O₂","Grzałki sond","EGR / VVT"}:
            new String[]{"NMHC","NOx / SCR","","Doładowanie","","Czujniki spalin","Filtr cząstek","EGR / VVT"};
        for(int i=0;i<3;i++)if((a[1]&(1<<i))!=0)s.append("\n").append(cont[i]).append((a[1]&(16<<i))==0?" · gotowy":" · niegotowy");
        for(int i=0;i<8;i++)if(!tests[i].isEmpty() && (a[2]&(1<<i))!=0)s.append("\n").append(tests[i]).append((a[3]&(1<<i))==0?" · gotowy":" · niegotowy");
        return s.toString();
    }
    static boolean readable(String request) {return request!=null && request.matches("(01[0-9A-F]{2}|22[0-9A-F]{4})");}
    static boolean vin(String s){return s!=null && s.matches("[A-HJ-NPR-Z0-9]{17}")&&!s.matches("(.)\\1{16}");}
}
