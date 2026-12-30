package pl.calisil.panel;

import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import java.util.*;

final class Records extends SQLiteOpenHelper {
    private static volatile Records db;
    static synchronized Records get(Context c){if(db==null)db=new Records(c.getApplicationContext());return db;}
    private Records(Context c){super(c,"obd.db",null,1);setWriteAheadLoggingEnabled(true);}
    @Override public void onConfigure(SQLiteDatabase d){d.setForeignKeyConstraintsEnabled(true);}
    @Override public void onCreate(SQLiteDatabase d){
        d.execSQL("CREATE TABLE trips(id INTEGER PRIMARY KEY AUTOINCREMENT, car TEXT NOT NULL, started INTEGER, ended INTEGER, title TEXT, notes TEXT)");
        d.execSQL("CREATE INDEX tripsCar ON trips(car,id)");
        d.execSQL("CREATE TABLE samples(seq INTEGER PRIMARY KEY, trip INTEGER NOT NULL REFERENCES trips(id) ON DELETE CASCADE, ts INTEGER NOT NULL, field TEXT, name TEXT, unit TEXT, value REAL, ecu TEXT, estimated INTEGER, note TEXT)");
        d.execSQL("CREATE INDEX sampleOrder ON samples(trip,seq)");
        d.execSQL("CREATE TABLE reports(id INTEGER PRIMARY KEY AUTOINCREMENT, car TEXT NOT NULL, ts INTEGER, title TEXT, body TEXT)");
        d.execSQL("CREATE INDEX reportCar ON reports(car,id)");
    }
    @Override public void onUpgrade(SQLiteDatabase d,int old,int next){throw new IllegalStateException("Nieznany format danych OBD");}
    long start(Car car,String label,String notes){
        ContentValues v=new ContentValues();v.put("car",car.id);v.put("title",label);v.put("started",System.currentTimeMillis());v.put("notes",notes);
        return getWritableDatabase().insertOrThrow("trips",null,v);
    }
    void closeTrip(long trip){
        if(trip>0)getWritableDatabase().execSQL("UPDATE trips SET ended=? WHERE id=?",new Object[]{System.currentTimeMillis(),trip});
    }
    long report(Car car,String title,String body){
        ContentValues v=new ContentValues();v.put("car",car.id);v.put("title",title);v.put("ts",System.currentTimeMillis());v.put("body",body);
        return getWritableDatabase().insertOrThrow("reports",null,v);
    }
    void save(long trip,List<Point> rows){
        if(trip<=0||rows.isEmpty())return;
        SQLiteDatabase d=getWritableDatabase();d.beginTransactionNonExclusive();
        try{
            for(Point p:rows)d.execSQL("INSERT INTO samples(trip,ts,field,name,unit,value,ecu,estimated,note) VALUES(?,?,?,?,?,?,?,?,?)",
                new Object[]{trip,p.ts,p.id,p.name,p.unit,p.value,p.ecu,p.estimated?1:0,p.note});
            d.setTransactionSuccessful();
        }finally{d.endTransaction();}
    }
    Cursor samples(long id,long after,int limit){
        return getReadableDatabase().rawQuery("SELECT seq,ts,field,name,unit,value,ecu,estimated,note FROM samples WHERE trip=? AND seq>? ORDER BY seq"+(limit>0?" LIMIT "+limit:""),
                new String[]{""+id,""+after});
    }
    static final class Item {
        final long id,time,end;final String title,text;final boolean session;
        Item(Cursor c,boolean trip){id=c.getLong(0);time=c.getLong(1);title=c.getString(2);text=c.getString(3);end=c.getLong(4);session=trip;}
    }
    List<Item> history(String car,boolean trip,int offset){
        String sql=trip?"SELECT id,started,title,notes,ended FROM trips":"SELECT id,ts,title,body,ts FROM reports";
        List<Item> rows=new ArrayList<>();
        try(Cursor c=getReadableDatabase().rawQuery(sql+" WHERE car=? ORDER BY id DESC LIMIT 25 OFFSET "+offset,new String[]{car})){
            while(c.moveToNext())rows.add(new Item(c,trip));
        }
        return rows;
    }
    void delete(Item item,String owner){getWritableDatabase().delete(item.session?"trips":"reports","id=? AND car=?",new String[]{""+item.id,owner});}
}

