package pl.calisil.panel;

import android.content.*;
import java.util.*;

final class Car {
    static final String[] types={"Bluetooth Classic","Bluetooth LE","Wi-Fi / TCP","USB OTG"};
    static final String defaults="0C,0D,05,42,06,07",graphs="0C,0D,05";
    final String id;
    final SharedPreferences p,global;
    static SharedPreferences settings(Context c){return c.getSharedPreferences("obd3",0);}
    Car(Context c){this(c,settings(c).getString("selected","default"));}
    Car(Context c,String key){id=key;global=settings(c);p=c.getSharedPreferences("car_"+id,0);}
    static List<String> ids(Context c){return new ArrayList<>(Arrays.asList(settings(c).getString("cars","default").split(",")));}
    static void select(Context c,String id){settings(c).edit().putString("selected",id).apply();}
    static Car create(Context c,boolean civic){
        Car car=new Car(c,UUID.randomUUID().toString());
        List<String> ids=ids(c);ids.add(car.id);
        SharedPreferences.Editor e=car.p.edit().putString("name",civic?"Civic VIII UFO":"Auto "+ids.size());
        if(civic)e.putString("brand","Honda").putString("model","Civic VIII UFO · EU")
            .putString("engine","1.8 i-VTEC R18A2").putString("cc","1799").putString("fuel","Benzyna")
            .putBoolean("lpg",true).putString("board.1","0C,0D,05,06,07,10,0B,0F,14,42,2C,2D")
            .putString("graphs","06,07,0C,10");
        e.apply();car.global.edit().putString("cars",String.join(",",ids)).putString("selected",car.id).apply();return car;
    }
    static Car match(Context c,Car old,String vin){
        if(!old.global.getBoolean("vinAuto",false)||!Pids.vin(vin))return old;
        for(String id:ids(c)){
            Car other=new Car(c,id);
            if(vin.equals(other.s("vin",""))){select(c,id);return other;}
        }
        return old;
    }
    String s(String k,String d){return p.getString(k,d);}
    int i(String k,int d){try{return Integer.parseInt(s(k,""));}catch(Exception e){return d;}}
    double num(String k,double d){try{double x=Double.parseDouble(s(k,"").replace(',','.'));return Double.isFinite(x)?x:d;}catch(Exception e){return d;}}
    boolean b(String k){return p.getBoolean(k,false);}
    void set(String k,Object v){if(v instanceof Boolean)p.edit().putBoolean(k,(Boolean)v).apply();else p.edit().putString(k,String.valueOf(v)).apply();}
    String name(){return s("name","Mój samochód");}
    String mode(){return types[DriveRules.limit(i("type",0),0,3)];}
    String adapter(){
        int type=i("type",0);
        return type==2?s("ip","192.168.0.10")+":"+i("port",35000):s("label"+type,"Wybierz adapter");
    }
    boolean ready(){return i("type",0)==2 || !s("device"+i("type",0),"").isEmpty();}
    String boardKey(){return "board."+s("active","1");}
    List<String> list(String key,String def){
        List<String> ids=new ArrayList<>();
        for(String s:s(key,def).split(","))if(!s.isEmpty()&&!ids.contains(s))ids.add(s);
        return ids;
    }
    List<String> board(){return list(boardKey(),defaults);}
    List<String> recording(){return list("log",String.join(",",board()));}
    boolean alarm(String key,double v){return v<num("lo."+key,Double.NEGATIVE_INFINITY)||v>num("hi."+key,Double.POSITIVE_INFINITY);}
    double afr(){return num("afr",s("fuel","Benzyna").equalsIgnoreCase("Benzyna")&&!b("lpg")?14.7:0);}
    double density(){return num("density",s("fuel","Benzyna").equalsIgnoreCase("Benzyna")&&!b("lpg")?745:0);}
    // Per-profile extended fields: read-only requests, no scripts, arbitrary commands or writes.
    Map<String,Pids.Def> defs(){
        Map<String,Pids.Def> d=new LinkedHashMap<>(Pids.all);
        for(String key:list("custom","")){
            String st=key+".";
            String cmd=s(st+"cmd","");
            if(Pids.readable(cmd))d.put(key,new Pids.Def(key,cmd,s(st+"name",key),s(st+"unit",""),
                    i(st+"pos",0),i(st+"size",1),num(st+"factor",1),num(st+"bias",0),b(st+"signed"),-1));
        }
        return d;
    }
    int delay(){return DriveRules.limit(i("interval",120),30,5000);}
    int timeout(){return DriveRules.limit(i("timeout",2400),500,15000);}
    int protocol(){return DriveRules.limit(i("protocol",0),0,9);}
}

