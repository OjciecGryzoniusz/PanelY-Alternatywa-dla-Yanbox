package pl.calisil.panel;

import java.util.*;

/** All calculations require fresh measurements. Do not equate LPG and petrol volumes. */
final class Trip {
    double distance,used,pairedDistance,pairedLitres;
    long previous=-1;
    Double lastSpeed,lastRate;
    Map<String,Double> values(long now,Map<String,Double> fresh,double tank,double afr,double density){
        Map<String,Double> result=new LinkedHashMap<>();
        Double speed=fresh.get("0D"),rate=fresh.get("5E"),maf=fresh.get("10"),level=fresh.get("2F");
        Double lambda=fresh.get("24");
        if(lambda==null)lambda=fresh.get("34");
        if(lambda!=null && lambda>0 && afr>0)result.put("AFR",lambda*afr);
        if(maf!=null && density>0 && afr>0){
            double estimate=maf*3600/(density*afr*(lambda!=null&&lambda>0?lambda:1.));
            if(rate==null)rate=estimate;
            result.put("RATE",estimate);
        }
        if(fresh.containsKey("0B")&&fresh.containsKey("33"))result.put("BOOST",fresh.get("0B")-fresh.get("33"));
        if(fresh.containsKey("62")&&fresh.containsKey("63")){
            double torque=fresh.get("62")*fresh.get("63")/100.;
            result.put("TORQUE",torque);
            if(fresh.containsKey("0C"))result.put("KW",torque*fresh.get("0C")*Math.PI/30000);
        }
        if(rate!=null && speed!=null && speed>0)result.put("NOW",100*rate/speed);
        double dt=(now-previous)/3600000.;
        if(previous>=0 && dt>0 && now-previous<=10000){
            boolean km=lastSpeed!=null&&speed!=null, litres=lastRate!=null&&rate!=null;
            double dx=km?(speed+lastSpeed)*dt*.5:0, df=litres?(rate+lastRate)*dt*.5:0;
            if(km){distance+=dx;result.put("TRIP",distance);}
            if(litres){used+=df;result.put("USED",used);}
            if(km&&litres){pairedDistance+=dx;pairedLitres+=df;}
        }
        if(pairedDistance>=.05){
            double avg=pairedLitres*100/pairedDistance;
            result.put("AVG",avg);
            if(avg>0&&level!=null&&tank>0)result.put("RANGE",level*tank/avg);
        }
        previous=now;lastSpeed=speed;lastRate=rate;
        return result;
    }
}

