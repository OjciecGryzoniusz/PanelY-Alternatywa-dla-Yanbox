package pl.calisil.panel;

import android.database.Cursor;

final class Point {
    final String id,name,unit,ecu,note;
    final long ts;final Double value;final boolean estimated;
    Point(long t,String key,String title,String units,Double v,String source,boolean estimate,String s){
        ts=t;id=key;name=title;unit=units;value=v;ecu=source;estimated=estimate;note=s;
    }
    static Point marker(String msg){return new Point(System.currentTimeMillis(),"#","Znacznik","",null,"",false,msg);}
    static Point from(Cursor c){return new Point(c.getLong(1),c.getString(2),c.getString(3),c.getString(4),c.isNull(5)?null:c.getDouble(5),c.getString(6),c.getInt(7)!=0,c.getString(8));}
    String shown(){return value==null?note:(estimated?"≈ ":"")+Pids.fmt(value)+" "+unit;}
}

