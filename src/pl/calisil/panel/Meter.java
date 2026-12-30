package pl.calisil.panel;

import android.graphics.*;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.util.*;

final class Meter extends View {
    final ObdActivity a;final Pids.Def d;final int style;
    final TextPaint paint=new TextPaint(Paint.ANTI_ALIAS_FLAG);
    final Path line=new Path();
    Meter(ObdActivity activity,Pids.Def def,int type){
        super(activity);a=activity;d=def;style=type;
        setBackground(a.shape(a.card,17));paint.setTypeface(Typeface.create("sans-serif-medium",0));
    }
    void label(Canvas c,String s,float size,float y,int color){
        paint.setStyle(Paint.Style.FILL);paint.setColor(color);paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(size);
        float w=getWidth()-a.dp(16);
        if(paint.measureText(s)>w)paint.setTextSize(Math.max(a.dp(11),size*w/paint.measureText(s)));
        c.drawText(TextUtils.ellipsize(s,paint,w,TextUtils.TruncateAt.END).toString(),getWidth()/2f,y,paint);
    }
    @Override protected void onDraw(Canvas c){
        float w=getWidth(),h=getHeight(),r=Math.min(w,h);
        ObdService s=a.live();Point p=s==null?null:s.value(d.id);
        int color=p!=null&&a.flag("warnings")&&a.car.alarm(d.id,p.value)?a.hue(3):a.color(d.id);
        label(c,d.name,a.dp(15),a.dp(24),a.ink);
        label(c,d.unit+(p!=null&&!p.estimated?"   ·   "+p.ecu:""),a.dp(13),h-a.dp(12),a.muted);
        String val=p==null?"—":(p.estimated?"≈ ":"")+Pids.fmt(p.value);
        if(p!=null&&(style==1||style==3)){
            double min=a.car.num("lo."+d.id,d.unit.equals("°C")?-40:d.name.contains("FT")?-100:0);
            double max=a.car.num("hi."+d.id,d.id.equals("0C")?8000:d.id.equals("0D")?240:d.unit.equals("%")?100:
                d.unit.equals("°C")?150:d.unit.equals("V")?18:Math.max(1,Math.pow(10,Math.ceil(Math.log10(Math.max(1,p.value))))));
            float f=(float)Math.max(0,Math.min(1,(p.value-min)/Math.max(.001,max-min)));
            for(int i=0;i<2;i++){
                paint.setColor(i==0?a.surface:color);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeWidth(a.dp(6));
                float amount=i==0?1:f;
                if(style==1){
                    paint.setStyle(Paint.Style.STROKE);float q=.33f*r;
                    c.drawArc(w/2-q,h*.61f-q,w/2+q,h*.61f+q,155,230*amount,false,paint);
                }else if(amount>0)c.drawLine(a.dp(16),h*.715f,a.dp(16)+(w-a.dp(32))*amount,h*.715f,paint);
            }
        }
        if(style==2&&s!=null){
            List<Point> xs=s.chart(d.id);Stats bounds=new Stats(xs,Long.MIN_VALUE,Long.MAX_VALUE);
            if(xs.size()>1)plot(c,paint,line,xs,bounds,xs.get(0).ts,xs.get(xs.size()-1).ts,a.dp(15),h*.58f,w-a.dp(15),h*.76f,color,a.dp(2));
        }
        label(c,val,(style==1?.17f:style==2?.21f:.255f)*r,(style==1?.67f:style==2?.5f:.58f)*h,p==null?a.muted:color);
    }
    static class Stats {
        double min=Double.MAX_VALUE,max=-Double.MAX_VALUE,sum;int n;
        Stats(List<Point> pts,long start,long end){
            for(Point p:pts)if(p.ts>=start&&p.ts<=end&&p.value!=null){
                min=Math.min(min,p.value);max=Math.max(max,p.value);sum+=p.value;n++;
            }
        }
        String text(){return n==0?"—":"min "+Pids.fmt(min)+"   ·   śr. "+Pids.fmt(sum/n)+"   ·   maks "+Pids.fmt(max);}
    }
    static void plot(Canvas c,Paint paint,Path line,List<Point> rows,Stats values,long start,long end,float left,float top,float right,float bottom,int col,int width){
        if(values.n<1)return;
        line.reset();long prev=0;float x=0,y=0;
        for(Point p:rows){
            if(p.ts<start||p.ts>end||p.value==null)continue;
            x=left+(right-left)*(p.ts-start)/Math.max(1,end-start);
            y=bottom-(bottom-top)*(values.max==values.min?.5f:(float)((p.value-values.min)/(values.max-values.min)));
            if(prev==0||p.ts-prev>15000)line.moveTo(x,y);else line.lineTo(x,y);
            prev=p.ts;
        }
        paint.setColor(col);paint.setStrokeWidth(width);paint.setStyle(Paint.Style.STROKE);
        c.drawPath(line,paint);paint.setStyle(Paint.Style.FILL);c.drawCircle(x,y,width*1.35f,paint);
    }
    static final class Chart extends View {
        final ObdActivity a;final List<String> ids;final Map<String,List<Point>> recorded;
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);final Path path=new Path();
        final ScaleGestureDetector scale;
        final Map<String,Stats> stats=new HashMap<>();
        long span=60000,offset,endAt,base;
        float start;
        Chart(ObdActivity owner,List<String> fields,Map<String,List<Point>> history){
            super(owner);a=owner;ids=fields;recorded=history;
            setBackground(a.shape(a.card,18));
            scale=new ScaleGestureDetector(a,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
                @Override public boolean onScale(ScaleGestureDetector d){zoom(d.getScaleFactor());return true;}
            });
        }
        void reset(){offset=0;span=60000;invalidate();}
        void zoom(float v){span=Math.max(2000L,Math.min(3600000L,(long)(span/v)));invalidate();}
        @Override public boolean onTouchEvent(MotionEvent e){
            scale.onTouchEvent(e);
            switch(e.getActionMasked()){
                case 0:start=e.getX();base=offset;getParent().requestDisallowInterceptTouchEvent(true);break;
                case 2:if(!scale.isInProgress()){offset=Math.max(0,base+(long)((e.getX()-start)*span/getWidth()));invalidate();}break;
                case 1:case 3:getParent().requestDisallowInterceptTouchEvent(false);break;
            }return true;
        }
        int tint(int i){
            int n=a.car.i("color."+ids.get(i),0);
            return n==0?a.hue(i%6):a.hue(n);
        }
        @Override protected void onDraw(Canvas c){
            long end=(endAt>0?endAt:System.currentTimeMillis())-offset,from=end-span;
            float w=getWidth(),h=getHeight(),m=a.dp(16),bottom=h-a.dp(34);
            paint.setStrokeWidth(1);paint.setColor(a.surface);paint.setStyle(Paint.Style.STROKE);
            for(int i=0;i<=4;i++)c.drawLine(m,m+(bottom-m)*i/4,w-m,m+(bottom-m)*i/4,paint);
            paint.setColor(a.muted);paint.setTextSize(a.dp(13));paint.setStyle(Paint.Style.FILL);
            c.drawText(android.text.format.DateFormat.format("HH:mm:ss",from).toString(),m,h-a.dp(10),paint);
            paint.setTextAlign(Paint.Align.RIGHT);
            c.drawText(android.text.format.DateFormat.format("HH:mm:ss",end).toString(),w-m,h-a.dp(10),paint);
            paint.setTextAlign(Paint.Align.LEFT);
            int total=0;
            for(int i=0;i<ids.size();i++){
                String id=ids.get(i);
                List<Point> rows=recorded!=null?recorded.get(id):a.live()==null?null:a.live().chart(id);
                if(rows==null){stats.remove(id);continue;}
                Stats r=new Stats(rows,from,end);stats.put(id,r);total+=r.n;
                plot(c,paint,path,rows,r,from,end,m,m,w-m,bottom,tint(i),a.dp(2));
            }
            if(total==0)c.drawText("Brak próbek w tym przedziale",m,h/2,paint);
        }
        void legend(LinearLayout parent,List<Runnable> updates){
            for(int i=0;i<ids.size();i++){
                String k=ids.get(i);Pids.Def d=a.defs.get(k);
                LinearLayout l=a.box(false);a.add(parent,l,-2);l.setPadding(a.dp(10),a.dp(10),a.dp(10),a.dp(10));
                Point historic=recorded==null||recorded.get(k)==null?null:recorded.get(k).get(0);
                String title=historic!=null?historic.name+" · "+historic.unit:d==null?k:d.name+" · "+d.unit;
                a.text(l,"●  "+title,16,tint(i),true);TextView t=a.note(l,"");
                if(d!=null&&recorded==null)a.action(l,a.card,()->a.edit(k,false));
                updates.add(()->{Stats s=stats.get(k);t.setText(s==null?"—":s.text());});
            }
        }
    }
}
