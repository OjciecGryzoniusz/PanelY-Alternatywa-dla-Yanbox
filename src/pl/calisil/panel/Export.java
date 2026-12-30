package pl.calisil.panel;

import android.content.Context;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import android.util.JsonWriter;
import java.io.*;
import java.util.*;
import java.time.Instant;

final class Export {
    static final String[] types={"CSV","JSON","PDF"};
    static final String[] mime={"text/csv","application/json","application/pdf"};
    static String iso(long t){return Instant.ofEpochMilli(t).toString();}
    static String cell(String v){
        String clean=v.trim();
        if(!clean.isEmpty()&&"@=+-".indexOf(clean.charAt(0))>=0)v="'"+v;
        return "\""+v.replace("\"","\"\"")+"\"";
    }
    static void csv(Records db,Records.Item item,Writer out)throws IOException{
        out.write("\ufeff");
        if(!item.session){
            out.write("id,utc,ms,title,report\r\n"+item.id+","+iso(item.time)+","+item.time+","+cell(item.title)+","+cell(item.text)+"\r\n");return;
        }
        out.write("session,vehicle,utc,ms,field,name,value,unit,ecu,estimated,note\r\n");
        try(Cursor c=db.samples(item.id,0,0)){
            while(c.moveToNext()){
                Point p=Point.from(c);
                out.write(item.id+","+cell(item.title)+","+iso(p.ts)+","+p.ts+","+cell(p.id)+","+cell(p.name)+","+(p.value==null?"":p.value)+","+cell(p.unit)+","+cell(p.ecu)+","+p.estimated+","+cell(p.note)+"\r\n");
            }
        }
    }
    static void json(Records db,Records.Item item,Writer out)throws IOException{
        JsonWriter w=new JsonWriter(out);
        w.beginObject().name("id").value(item.id).name("utc").value(iso(item.time)).name("ms").value(item.time)
            .name("title").value(item.title).name(item.session?"notes":"report").value(item.text);
        if(item.session){
            if(item.end>0)w.name("endUtc").value(iso(item.end));
            w.name("samples").beginArray();
            try(Cursor c=db.samples(item.id,0,0)){
                while(c.moveToNext()){
                    Point p=Point.from(c);
                    w.beginObject().name("ms").value(p.ts).name("utc").value(iso(p.ts)).name("field").value(p.id).name("name").value(p.name)
                        .name("value").value((Number)p.value).name("unit").value(p.unit).name("ecu").value(p.ecu).name("estimated").value(p.estimated)
                        .name("note").value(p.note).endObject();
                }
            }
            w.endArray();
        }
        w.endObject();w.flush();
    }
    static final class Pages {
        final PdfDocument doc;final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        PdfDocument.Page page;int y=850,n;
        Pages(PdfDocument p){doc=p;}
        void line(String s){
            if(y>796){
                finish();page=doc.startPage(new PdfDocument.PageInfo.Builder(595,842,++n).create());
                Canvas c=page.getCanvas();paint.setColor(0xff172232);c.drawRect(0,0,595,57,paint);
                paint.setColor(0xffffcd4a);paint.setTextSize(17);c.drawText("PANEL Y     /     OBD-II",32,34,paint);
                paint.setColor(Color.WHITE);paint.setTextSize(12);c.drawText(""+n,538,34,paint);
                y=89;paint.setColor(0xff172232);
            }
            page.getCanvas().drawText(s,32,y,paint);y+=17;
        }
        void text(String content){
            paint.setTextSize(12);
            for(String s:content.split("\n",-1)){
                while(s.length()>0&&paint.measureText(s)>529){
                    int len=Math.max(1,paint.breakText(s,true,529,null));line(s.substring(0,len));s=s.substring(len);
                }
                line(s);
            }
        }
        void finish(){if(page!=null){doc.finishPage(page);page=null;}}
    }
    static void pdf(Records db,Records.Item item,OutputStream out)throws IOException{
        PdfDocument doc=new PdfDocument();try{
            Pages pages=new Pages(doc);
            try{
                pages.text(item.title+"    /    #"+item.id+"    /    "+iso(item.time));
                if(item.session&&item.end!=0)pages.text("Koniec  "+iso(item.end));
                pages.text(item.text+"\n");
                if(item.session){
                    Map<String,double[]> stats=new LinkedHashMap<>();
                    int markers=0;
                    try(Cursor c=db.samples(item.id,0,0)){
                        while(c.moveToNext()){
                            Point p=Point.from(c);
                            if(p.value==null){if(markers++<250)pages.text(iso(p.ts)+"   "+p.note);continue;}
                            String k=(p.estimated?"≈ ":"")+p.name+" ["+p.unit+"]  "+p.ecu;
                            double[] x=stats.computeIfAbsent(k,z->new double[]{p.value,p.value,0,0});
                            x[0]=Math.min(x[0],p.value);x[1]=Math.max(x[1],p.value);x[2]+=p.value;x[3]++;
                        }
                    }
                    pages.text("\nParametry   /   minimum, średnia, maksimum i liczba próbek");
                    for(Map.Entry<String,double[]> e:stats.entrySet()){
                        double[] x=e.getValue();pages.text(e.getKey()+"     "+Pids.fmt(x[0])+"   /   "+Pids.fmt(x[2]/x[3])+"   /   "+Pids.fmt(x[1])+"   ("+(long)x[3]+")");
                    }
                    pages.text("\n≈ oznacza szacunek. Pełne próbki i wszystkie znaczniki znajdziesz w CSV lub JSON.");
                }
            }finally{pages.finish();}
            doc.writeTo(out);
        }finally{doc.close();}
    }
    static void write(Context c,Records.Item item,int type,OutputStream stream)throws IOException{
        Records db=Records.get(c);
        try(OutputStream out=new BufferedOutputStream(stream)){
            if(type==2)pdf(db,item,out);
            else{
                Writer writer=new OutputStreamWriter(out,"UTF-8");
                if(type==0)csv(db,item,writer);else json(db,item,writer);
                writer.flush();
            }
        }
    }
}
