package pl.calisil.panel;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.*;
import android.widget.*;
import java.util.*;
import java.io.*;

final class Journal {
    final ObdActivity a;
    boolean sessions;int page;
    Records.Item pending;int format;Playback playback;
    Journal(ObdActivity activity){a=activity;}
    static String time(long t){return android.text.format.DateFormat.format("dd.MM.yyyy  HH:mm:ss",t).toString();}
    void cancel(){if(playback!=null)playback.stop();}
    interface Task<T>{T run()throws Exception;}
    <T> void async(Task<T> work,java.util.function.Consumer<T> success){
        ObdActivity.IO.execute(()->{
            try{T obj=work.run();a.ui.post(()->{if(a.available())success.accept(obj);});}
            catch(Exception e){a.ui.post(()->{if(a.available())a.toast("Błąd · "+ObdActivity.err(e));});}
        });
    }
    void view(){
        LinearLayout row=a.row(a.body);
        a.btn(row,"Raporty",!sessions,()->{sessions=false;page=0;a.redraw();});
        a.btn(row,"Sesje",sessions,()->{sessions=true;page=0;a.redraw();});
        int version=a.buildNo,offset=page*25;boolean trip=sessions;String car=a.car.id;
        TextView busy=a.note(a.body,"Wczytywanie…");
        async(()->Records.get(a).history(car,trip,offset),items->{
            if(version!=a.buildNo)return;
            busy.setText(items.isEmpty()?"Brak wpisów":"Strona "+(page+1)+"  ·  "+a.car.name());
            for(Records.Item item:items){
                LinearLayout l=a.section();a.title(l,item.title);
                a.note(l,time(item.time)+"   #"+item.id+(trip?(item.end>0?"\nKoniec · "+time(item.end):"\nSesja otwarta lub przerwana"):""));
                LinearLayout r=a.row(l);
                a.button(r,trip?"Odtwórz":"Czytaj",()->{if(trip)new Playback(item).start();else a.message(item.title+"\n"+time(item.time),item.text);});
                a.button(r,"Eksport",()->export(item));
                a.button(r,"Usuń",()->{
                    if(active(item)){a.toast("Najpierw zakończ zapis");return;}
                    a.confirm("Usunąć wpis?",item.title+" · "+time(item.time),"Usuń",()->async(()->{Records.get(a).delete(item,car);return true;},unused->a.redraw()));
                });
            }
            if(page>0)a.button(a.body,"Nowsze",()->{page--;a.go(6);});
            if(items.size()==25)a.button(a.body,"Starsze",()->{page++;a.go(6);});
        });
    }
    boolean active(Records.Item item){return item.session&&a.live()!=null&&a.live().trip==item.id;}
    void export(Records.Item item){
        if(active(item)){a.toast("Zakończ nagranie przed eksportem");return;}
        a.choose("Eksportuj · #"+item.id,new String[]{"CSV · arkusz","JSON · pełne dane","PDF · raport"},type->
            a.choose("Plik może zawierać VIN i dane auta",new String[]{"Zapisz w plikach","Udostępnij…"},action->{
                if(action==0){
                    pending=item;format=type;
                    Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType(Export.mime[type]).addCategory(Intent.CATEGORY_OPENABLE);
                    i.putExtra(Intent.EXTRA_TITLE,"PanelY-"+(item.session?"sesja":"raport")+"-"+item.id+"."+Export.types[type].toLowerCase(Locale.ROOT));
                    try{a.startActivityForResult(i,801);}catch(ActivityNotFoundException e){a.toast("Brak systemowego menedżera plików");}
                }else{
                    a.toast("Przygotowuję plik…");
                    async(()->ObdFiles.build(a,item,type),f->{
                        Uri uri=Uri.parse("content://"+ObdFiles.AUTHORITY+"/"+f.getName());
                        Intent share=new Intent(Intent.ACTION_SEND).setType(Export.mime[type]).putExtra(Intent.EXTRA_STREAM,uri);
                        share.setClipData(ClipData.newRawUri("Panel Y",uri));share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        try{a.startActivity(Intent.createChooser(share,"Udostępnij raport"));}catch(Exception e){a.toast("Brak aplikacji do udostępniania");}
                    });
                }
            }));
    }
    void save(Uri uri){
        Records.Item item=pending;int type=format;pending=null;
        if(item==null){a.toast("Wybierz plik ponownie");return;}
        async(()->{
            OutputStream stream=a.getContentResolver().openOutputStream(uri,"wt");
            if(stream==null)throw new IOException("Nie udało się otworzyć pliku");
            Export.write(a,item,type,stream);return true;
        },v->a.toast("Zapisano plik "+Export.types[type]));
    }
    final class Playback {
        final Records.Item item;
        final ArrayList<Point> rows=new ArrayList<>();
        final ArrayList<String> ids=new ArrayList<>();
        final Map<String,List<Point>> curves=new LinkedHashMap<>();
        final List<Runnable> legends=new ArrayList<>();
        final Handler handler=new Handler(Looper.getMainLooper());
        final LinearLayout box=a.box(false);final ScrollView scroll=new ScrollView(a);
        final SeekBar bar=new SeekBar(a);
        TextView now,play,scale,marker;
        int pos,speed=1;
        boolean playing,closed,loading;
        long cursor;
        Meter.Chart chart;
        Playback(Records.Item it){item=it;}
        void start(){
            cancel();playback=this;
            scroll.addView(box);box.setBackgroundColor(a.bg);box.setPadding(a.dp(12),a.dp(12),a.dp(12),a.dp(12));
            now=a.note(box,"Wczytywanie próbek…");marker=a.note(box,"");
            a.add(box,bar,-2);LinearLayout tools=a.row(box);
            play=a.button(tools,"Start",()->{if(playing)pause();else{if(pos>=rows.size()-1&&cursor==0)pos=0;playing=true;advance();}});
            scale=a.button(tools,"1×",()->{speed=speed==1?4:speed==4?16:1;scale.setText(speed+"×");});
            a.button(tools,"Od nowa",()->{pause();cursor=0;load(false);});
            bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onStartTrackingTouch(SeekBar s){pause();}
                public void onStopTrackingTouch(SeekBar s){}
                public void onProgressChanged(SeekBar s,int i,boolean user){if(user){pos=i;draw();}}
            });
            AlertDialog dialog=new AlertDialog.Builder(a).setTitle(item.title).setView(scroll).setPositiveButton("Zamknij",null).create();
            dialog.setOnDismissListener(x->stop());dialog.show();load(false);
        }
        void pause(){playing=false;play.setText("Start");handler.removeCallbacksAndMessages(null);}
        void stop(){closed=true;pause();}
        void load(boolean resume){
            if(loading)return;loading=true;
            long after=cursor;
            async(()->{
                List<Point> pts=new ArrayList<>();long last=after;
                try(Cursor c=Records.get(a).samples(item.id,after,501)){
                    while(c.moveToNext()&&pts.size()<500){pts.add(Point.from(c));last=c.getLong(0);}
                }
                final long seq=last;
                return new AbstractMap.SimpleEntry<>(seq,pts);
            },data->{
                if(closed)return;loading=false;
                if(data.getValue().isEmpty()){pause();a.toast("Brak kolejnych próbek");if(rows.isEmpty())now.setText("Brak próbek");return;}
                cursor=data.getKey();rows.clear();rows.addAll(data.getValue());pos=0;ids.clear();curves.clear();legends.clear();
                while(box.getChildCount()>4)box.removeViewAt(4);
                for(Point p:rows)if(p.value!=null)curves.computeIfAbsent(p.id,k->new ArrayList<>()).add(p);
                for(String id:curves.keySet())if(ids.size()<8)ids.add(id);
                chart=new Meter.Chart(a,ids,curves);a.add(box,chart,a.dp(186));
                if(curves.size()>1)a.button(box,"Wybierz linie",()->{
                    List<String> all=new ArrayList<>(curves.keySet());String[] names=new String[all.size()];boolean[] check=new boolean[all.size()];
                    for(int i=0;i<names.length;i++){names[i]=curves.get(all.get(i)).get(0).name;check[i]=ids.contains(all.get(i));}
                    new AlertDialog.Builder(a).setTitle("Do ośmiu linii").setMultiChoiceItems(names,check,(d,i,x)->check[i]=x)
                    .setPositiveButton("Pokaż",(d,i)->{ids.clear();for(int j=0;j<check.length&&ids.size()<8;j++)if(check[j])ids.add(all.get(j));relegend();draw();}).show();
                });
                a.button(box,"Kolejne 500 próbek",()->{pause();load(false);});
                relegend();bar.setMax(rows.size()-1);draw();if(resume&&playing)advance();
            });
        }
        LinearLayout legend;
        void relegend(){
            if(legend!=null)box.removeView(legend);
            legend=a.box(false);a.add(box,legend,-2);legends.clear();chart.legend(legend,legends);
        }
        void draw(){
            if(rows.isEmpty())return;
            Point p=rows.get(pos);bar.setProgress(pos);now.setText(time(p.ts)+"   ·   "+(pos+1)+"/"+rows.size());
            marker.setText(p.name+" · "+p.shown());chart.endAt=p.ts;chart.invalidate();
            handler.removeCallbacks(updateLegend);handler.postDelayed(updateLegend,70);
        }
        final Runnable updateLegend=()->{for(Runnable task:legends)task.run();};
        void advance(){
            if(closed||!playing||loading)return;
            if(rows.isEmpty()){pause();return;}
            play.setText("Pauza");draw();
            if(pos>=rows.size()-1){if(rows.size()==500)load(true);else pause();return;}
            long delay=(rows.get(pos+1).ts-rows.get(pos).ts)/speed;
            handler.postDelayed(()->{pos++;advance();},Math.max(32,Math.min(5000,delay)));
        }
    }
}
