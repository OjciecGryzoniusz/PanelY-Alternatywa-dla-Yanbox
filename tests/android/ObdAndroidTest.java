package pl.calisil.panel;

import android.app.*;
import android.content.*;
import android.database.*;
import android.os.*;
import android.util.Log;
import org.json.*;
import java.util.*;
import java.io.*;
import java.util.function.BooleanSupplier;

/** Test-only instrumentation in a disposable package. No receiver, activity or test API added to Panel Y. */
public final class ObdAndroidTest extends Instrumentation {
    int passed;
    Context c;
    @Override public void onCreate(Bundle b){super.onCreate(b);start();}
    void check(boolean ok,String name){
        if(!ok)throw new AssertionError(name);
        passed++;Log.i("PanelTest",passed+" OK "+name);
    }
    void until(BooleanSupplier condition,int seconds,String name)throws Exception{
        long t=SystemClock.elapsedRealtime();
        while(!condition.getAsBoolean()&&SystemClock.elapsedRealtime()-t<seconds*1000L)Thread.sleep(150);
        check(condition.getAsBoolean(),name);
    }
    byte[] export(Records.Item item,int type)throws Exception{
        ByteArrayOutputStream buf=new ByteArrayOutputStream();Export.write(c,item,type,buf);return buf.toByteArray();
    }
    void data()throws Exception{
        Car car=Car.create(c,true);
        check(car.b("lpg")&&car.afr()==0&&car.s("engine","").contains("R18A2"),"Honda LPG");
        car.set("vin","TESTCAR00FXZ12345");Car other=Car.create(c,false);
        car.global.edit().putBoolean("vinAuto",true).apply();
        check(Car.match(c,other,"TESTCAR00FXZ12345").id.equals(car.id),"VIN");
        Records db=Records.get(c);
        long trip=db.start(car,"Test · dane","LPG");
        db.save(trip,Arrays.asList(new Point(123456,"05","Płyn","°C",83.0,"7E8",false,""),Point.marker("=A1,\"tekst\""),
          new Point(123460,"KW","Moc","kW",12.5,"≈",true,"")));
        db.closeTrip(trip);Records.Item item=db.history(car.id,true,0).get(0);
        check(item.id==trip&&item.end>=item.time,"SQLite trip");
        check(db.history(other.id,true,0).isEmpty(),"profile isolation");
        String csv=new String(export(item,0),"UTF-8");
        check(csv.contains("83.0")&&csv.contains("°C")&&csv.contains("'=A1")&&csv.contains("123456"),"CSV");
        JSONArray array=new JSONObject(new String(export(item,1),"UTF-8")).getJSONArray("samples");
        check(array.length()==3&&array.getJSONObject(1).isNull("value")&&array.getJSONObject(2).getBoolean("estimated"),"JSON");
        check(new String(export(item,2),0,4,"UTF-8").equals("%PDF"),"PDF");
        long r=db.report(car,"DTC","P0113\nP0401");
        Records.Item doc=db.history(car.id,false,0).get(0);
        check(r==doc.id&&new String(export(doc,0),"UTF-8").contains("P0113"),"DTC CSV");
        check(new JSONObject(new String(export(doc,1),"UTF-8")).getString("report").contains("P0401"),"DTC JSON");
        check(export(doc,2).length>600,"DTC PDF");
        db.delete(item,other.id);check(!db.history(car.id,true,0).isEmpty(),"owner protection");
        db.delete(item,car.id);try(Cursor x=db.samples(trip,0,0)){check(x.getCount()==0,"cascade");}
        car.set("type",2);car.set("ip","127.0.0.1");car.set("port",35000);car.set("timeout",10000);
        car.global.edit().putBoolean("background",true).putBoolean("recAuto",true).putBoolean("retry",true).apply();
        Log.i("PanelTest","Opening activity");
        ObdActivity a=(ObdActivity)startActivitySync(new Intent(c,ObdActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        check(a.page==0&&a.car.id.equals(car.id),"OBD activity");
        runOnMainSync(()->ObdService.start(a,true));
        until(()->ObdService.current!=null&&ObdService.current.connected,100,"foreground service");
        ObdService s=ObdService.current;
        until(()->s.test&&s.trip>0&&s.written>=2&&s.value("0C")!=null,60,"ELM live + auto record");
        check(s.value("0C").ecu.equals("7E8"),"stable source");
        check(s.command("MARK Test jazdy"),"marker submitted");
        for(int i=1;i<=8;i++){
            int n=i;runOnMainSync(()->a.go(n));check(a.page==n,"tab "+n);
        }
        runOnMainSync(()->a.go(0));
        check(s.command("SCAN"),"scan submitted");
        until(()->!db.history(car.id,false,0).get(0).title.equals("DTC"),90,"report saved");
        check(db.history(car.id,false,0).get(0).text.contains("P0113"),"DTC decoder");
        runOnMainSync(()->a.finish());Thread.sleep(6000);check(s.connected,"background");
        long first=s.trip;
        check(s.command("READ 22FFFF"),"simulate transport loss");
        until(()->s.connected&&s.trip>0&&s.trip!=first,90,"automatic reconnect + new session");
        boolean marked=false;
        try(Cursor x=db.samples(first,0,0)){
            while(x.moveToNext())if("Test jazdy".equals(Point.from(x).note))marked=true;
        }
        check(marked,"marker persisted");
        check(s.command("END"),"recording end");
        until(()->s.trip==0,30,"session closed");
        runOnMainSync(ObdService::stop);
        until(()->ObdService.current==null,30,"service stop");
    }
    @Override public void onStart(){
        c=getTargetContext();Bundle out=new Bundle();
        try{
            if(!"pl.calisil.panel.obdtest".equals(c.getPackageName()))throw new IllegalStateException("Tests require an isolated package");
            data();out.putString("result","OK "+passed);finish(Activity.RESULT_OK,out);
        }catch(Throwable e){Log.e("PanelTest","Failed",e);out.putString("error",Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,out);}
    }
}
