package pl.calisil.panel;

import android.app.*;
import android.content.*;
import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;

public final class ObdActivity extends Activity {
    static final ExecutorService IO=Executors.newSingleThreadExecutor();
    static final String[] TABS={"Pulpit","Dane na żywo","Wykresy","Diagnostyka","Błędy DTC","Dane pojazdu","Historia","Rejestrator","Ustawienia OBD"};
    static final String[] VIEWS={"Cyfrowy","Analogowy","Linia","Pasek"};
    static final String[] COLORS={"Motyw","Błękit","Zieleń","Koral","Fiolet","Bursztyn"};
    static final int[] INKS={0,0xff65beff,0xff64e1ad,0xffff857a,0xffbb9cf5,0xffffbc55};
    final Handler ui=new Handler(Looper.getMainLooper());
    final ArrayList<Runnable> updates=new ArrayList<>();
    final Setup setup=new Setup(this);
    final Journal journal=new Journal(this);
    int bg,card,surface,ink,muted,accent,highlight,page,buildNo;
    boolean day,resumed,online;
    String mode;
    LinearLayout root,body,tabs;
    ScrollView scroll;
    HorizontalScrollView nav;
    TextView state,connect,profile,rec;
    Car car;
    Map<String,Pids.Def> defs;
    ObdService live(){return ObdService.current;}
    int dp(int d){return Math.round(d*getResources().getDisplayMetrics().density);}
    boolean ready(){return live()!=null&&live().connected;}
    boolean available(){return !isFinishing()&&!isDestroyed();}
    boolean flag(String name){return ObdService.option(this,name);}
    void toast(String text){Toast.makeText(this,text,Toast.LENGTH_SHORT).show();}
    static String err(Throwable t){return t.getMessage()==null?t.getClass().getSimpleName():t.getMessage();}
    int hue(int n){return n<=0||n>=INKS.length?accent:(day?darker(INKS[n]):INKS[n]);}
    int darker(int v){return Color.rgb((int)(Color.red(v)*.52),(int)(Color.green(v)*.48),(int)(Color.blue(v)*.55));}
    int color(String id){return hue(car.i("color."+id,0));}
    GradientDrawable shape(int col,int r){GradientDrawable g=new GradientDrawable();g.setColor(col);g.setCornerRadius(dp(r));return g;}
    LinearLayout box(boolean row){
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(row?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        if(row)l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    void add(LinearLayout l,View child,int height){
        boolean row=l.getOrientation()==LinearLayout.HORIZONTAL;
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(row?0:-1,height,row?1:0);
        if(row&&l.getChildCount()>0)lp.setMarginStart(dp(7));
        if(!row&&l.getChildCount()>0)lp.topMargin=dp(8);
        l.addView(child,lp);
    }
    LinearLayout row(LinearLayout parent){LinearLayout l=box(true);add(parent,l,-2);return l;}
    LinearLayout section(){
        LinearLayout l=box(false);l.setBackground(shape(card,18));l.setPadding(dp(13),dp(13),dp(13),dp(13));add(body,l,-2);return l;
    }
    TextView text(LinearLayout parent,String s,int size,int col,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(col);
        if(bold)t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        if(parent!=null)add(parent,t,-2);return t;
    }
    TextView title(LinearLayout l,String s){return text(l,s,19,ink,true);}
    TextView note(LinearLayout l,String s){return text(l,s,14,muted,false);}
    void action(View v,int bg,Runnable r){
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x35bbbbbb),shape(bg,13),null));v.setFocusable(true);v.setOnClickListener(x->r.run());
    }
    TextView btn(LinearLayout parent,String label,boolean primary,Runnable task){
        TextView t=text(parent,label,15,primary?0xff111418:ink,true);
        t.setGravity(Gravity.CENTER);t.setMinHeight(dp(48));t.setPadding(dp(10),dp(8),dp(10),dp(8));
        action(t,primary?highlight:surface,task);return t;
    }
    TextView button(LinearLayout l,String label,Runnable task){return btn(l,label,false,task);}
    void choose(String caption,String[] options,IntConsumer select){
        new AlertDialog.Builder(this).setTitle(caption).setItems(options,(dialog,i)->select.accept(i)).setNegativeButton("Wróć",null).show();
    }
    void confirm(String caption,String msg,String yes,Runnable task){
        new AlertDialog.Builder(this).setTitle(caption).setMessage(msg).setNegativeButton("Anuluj",null).setPositiveButton(yes,(dialog,i)->task.run()).show();
    }
    void copy(String text){getSystemService(android.content.ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Panel Y",text));toast("Skopiowano");}
    void message(String title,String content){
        TextView t=new TextView(this);
        t.setTextSize(16);t.setPadding(dp(20),dp(12),dp(20),dp(14));t.setText(content);t.setTextIsSelectable(true);
        ScrollView s=new ScrollView(this);s.addView(t);
        new AlertDialog.Builder(this).setTitle(title).setView(s).setNeutralButton("Kopiuj",(d,i)->copy(content)).setPositiveButton("Zamknij",null).show();
    }
    final class Form {
        final String caption;final LinearLayout fields=box(false);
        final Map<String,EditText> inputs=new LinkedHashMap<>();
        final Map<String,Spinner> spinners=new HashMap<>();
        final Map<String,CheckBox> checks=new HashMap<>();
        Form(String title){caption=title;fields.setPadding(dp(20),dp(10),dp(20),dp(10));}
        void hint(String s){TextView t=new TextView(ObdActivity.this);t.setText(s);t.setTextSize(14);add(fields,t,-2);}
        void input(String k,String name,String value){
            hint(name);EditText v=new EditText(ObdActivity.this);v.setSingleLine(true);v.setSelectAllOnFocus(true);
            v.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            v.setText(value);v.setFilters(new InputFilter[]{new InputFilter.LengthFilter(120)});v.setContentDescription(name);inputs.put(k,v);add(fields,v,-2);
        }
        void setting(String k,String label,String def){input(k,label,car.s(k,def));}
        void spinner(String k,String label,String[] values,int index){
            hint(label);Spinner v=new Spinner(ObdActivity.this);
            ArrayAdapter<String> a=new ArrayAdapter<>(ObdActivity.this,android.R.layout.simple_spinner_dropdown_item,values);
            v.setAdapter(a);v.setSelection(Math.max(0,Math.min(index,values.length-1)));
            spinners.put(k,v);add(fields,v,dp(50));
        }
        void check(String k,String label,boolean checked){
            CheckBox v=new CheckBox(ObdActivity.this);v.setText(label);v.setChecked(checked);checks.put(k,v);add(fields,v,-2);
        }
        String get(String k){return inputs.get(k).getText().toString().trim();}
        int index(String k){return spinners.get(k).getSelectedItemPosition();}
        void require(boolean ok,String msg){if(!ok)throw new IllegalArgumentException(msg);}
        int number(String k,int lo,int hi){
            try{int i=Integer.parseInt(get(k));if(i>=lo&&i<=hi)return i;}catch(NumberFormatException ignored){}
            throw new IllegalArgumentException(inputs.get(k).getContentDescription()+" · "+lo+"–"+hi);
        }
        double decimal(String k,double def){
            if(get(k).isEmpty())return def;
            try{double v=Double.parseDouble(get(k).replace(',','.'));if(Double.isFinite(v)&&Math.abs(v)<1e10)return v;}catch(NumberFormatException ignored){}
            throw new IllegalArgumentException("Sprawdź pole "+inputs.get(k).getContentDescription());
        }
        void persist(){
            SharedPreferences.Editor e=car.p.edit();
            for(String key:inputs.keySet())e.putString(key,get(key));
            for(String key:checks.keySet())e.putBoolean(key,checks.get(key).isChecked());
            for(String key:spinners.keySet())e.putString(key,""+index(key));
            e.apply();
        }
        void show(Runnable save){show("Zapisz",save);}
        void show(String ok,Runnable save){
            ScrollView s=new ScrollView(ObdActivity.this);s.addView(fields);
            AlertDialog d=new AlertDialog.Builder(ObdActivity.this).setTitle(caption).setView(s).setNegativeButton("Anuluj",null).setPositiveButton(ok,null).create();
            d.show();d.getButton(-1).setOnClickListener(v->{
                try{save.run();d.dismiss();}catch(IllegalArgumentException ex){toast(err(ex));}
            });
        }
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);car=new Car(this);
        mode=car.global.getString("day","Automatycznie");
        day=mode.equals("Dzień")||mode.equals("Automatycznie")&&(getResources().getConfiguration().uiMode&48)==16;
        if(day)setTheme(android.R.style.Theme_Material_Light_NoActionBar);
        bg=day?0xffeef1f4:0xff101317;card=day?Color.WHITE:0xff1c222a;surface=day?0xffdfe6ed:0xff2b343f;
        ink=day?0xff131c27:0xfff6f7fa;muted=day?0xff46586e:0xffb7c3d1;
        highlight=Palette.accent(this);accent=day?darker(highlight):highlight;
        getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);
        if(day)getWindow().getDecorView().setSystemUiVisibility(0x2000|0x10);
        root=box(false);root.setBackgroundColor(bg);root.setPadding(dp(12),dp(6),dp(12),0);
        if(Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,i)->{
            Insets a=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(a.left+dp(12),a.top+dp(6),a.right+dp(12),a.bottom);return i;
        });
        LinearLayout top=box(true);add(root,top,-2);
        TextView back=button(null,"‹",this::finish);back.setContentDescription("Wróć do Panelu Y");back.setTextSize(26);top.addView(back,dp(44),dp(48));
        LinearLayout labels=box(false);add(top,labels,-2);
        profile=text(labels,"",16,ink,true);profile.setSingleLine();profile.setEllipsize(TextUtils.TruncateAt.END);
        state=text(null,"",13,muted,false);state.setMaxLines(2);state.setEllipsize(TextUtils.TruncateAt.END);labels.addView(state);
        labels.setOnClickListener(v->go(8));
        connect=btn(null,"Połącz",true,()->setup.connect());top.addView(connect,dp(96),dp(48));
        nav=new HorizontalScrollView(this);nav.setHorizontalScrollBarEnabled(false);
        tabs=box(true);nav.addView(tabs);add(root,nav,dp(48));
        for(int i=0;i<TABS.length;i++){
            int j=i;TextView v=button(null,TABS[i],()->go(j));v.setMinWidth(dp(84));tabs.addView(v,-2,dp(46));
        }
        scroll=new ScrollView(this);scroll.setFillViewport(true);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        body=box(false);body.setPadding(0,dp(10),0,dp(28));scroll.addView(body);setContentView(root);
        go(b==null?0:b.getInt("page"));
        if(b!=null)scroll.post(()->scroll.scrollTo(0,b.getInt("y")));
    }
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("page",page);b.putInt("y",scroll.getScrollY());}
    @Override protected void onResume(){
        super.onResume();resumed=true;ObdService.visibility(this,true);focus();ui.post(tick);
    }
    @Override protected void onPause(){
        resumed=false;ui.removeCallbacks(tick);ObdService.focus="";ObdService.browse=false;ObdService.visibility(this,false);
        super.onPause();
    }
    @Override protected void onDestroy(){setup.stopScan();journal.cancel();ui.removeCallbacksAndMessages(null);super.onDestroy();}
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==801&&result==RESULT_OK&&data!=null&&data.getData()!=null)journal.save(data.getData());
    }
    @Override public void onRequestPermissionsResult(int code,String[] p,int[] r){
        super.onRequestPermissionsResult(code,p,r);setup.permissions(code,r);
    }
    final Runnable tick=new Runnable(){
        public void run(){
            if(!resumed)return;
            ObdService s=live();
            if(online!=ready()||!car.id.equals(Car.settings(ObdActivity.this).getString("selected","default")))redraw();
            String label=s==null?ObdService.last:s.label();
            if(s!=null&&!s.warning.isEmpty())label="⚠ "+s.warning+(s.test?" · TEST":"");
            state.setText(label);state.setTextColor(s!=null&&!s.warning.isEmpty()?(day?0xffae2318:0xffff8c7c):muted);
            connect.setText(s==null||!s.connected&&!s.connecting&&!s.closing?"Połącz":"Rozłącz");
            if(ObdService.result!=null){
                String v=ObdService.result;ObdService.result=null;message("Wynik diagnostyki",v);if(page==6)redraw();
            }
            for(Runnable r:updates)r.run();
            ui.postDelayed(this,s==null?900:500);
        }
    };
    void focus(){
        ObdService.browse=page==1;
        ObdService.focus=page==2?car.s("graphs",Car.graphs):page==7?String.join(",",car.recording()):"";
    }
    void changed(){if(live()!=null)live().revision++;redraw();}
    void redraw(){
        int y=scroll.getScrollY();go(page);scroll.post(()->scroll.scrollTo(0,y));
    }
    void go(int n){
        page=n;buildNo++;updates.clear();body.removeAllViews();scroll.scrollTo(0,0);
        car=new Car(this);defs=car.defs();online=ready();focus();
        profile.setText(car.name());profile.setContentDescription("Profil · "+car.name());
        for(int i=0;i<TABS.length;i++){
            TextView t=(TextView)tabs.getChildAt(i);
            t.setBackground(shape(i==n?card:bg,13));t.setTextColor(i==n?accent:muted);t.setSelected(i==n);
        }
        nav.post(()->nav.smoothScrollTo(tabs.getChildAt(page).getLeft()-dp(20),0));
        switch(n){
            case 0:dashboard();break;
            case 1:sensors();break;
            case 2:graphs();break;
            case 3:diagnostics();break;
            case 4:faults();break;
            case 5:vehicle();break;
            case 6:journal.view();break;
            case 7:recorder();break;
            case 8:setup.view();break;
        }
        for(Runnable task:updates)task.run();
    }

    void fields(String key,String caption,List<String> items,int max){
        List<String> options=new ArrayList<>(defs.keySet());
        options.sort(Comparator.comparingInt(id->items.contains(id)?0:supports(defs.get(id))?1:2));
        String[] labels=new String[options.size()];boolean[] checked=new boolean[options.size()];
        for(int i=0;i<options.size();i++){
            String id=options.get(i);Pids.Def d=defs.get(id);
            labels[i]=d.name+"  ·  "+d.cmd+(online&&!supports(d)?"  —":"");checked[i]=items.contains(id);
        }
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(caption+" · do "+max)
            .setMultiChoiceItems(labels,checked,(d,i,selected)->checked[i]=selected)
            .setNegativeButton("Anuluj",null).setPositiveButton("Zapisz",null).create();
        dialog.show();dialog.getButton(-1).setOnClickListener(v->{
            List<String> next=new ArrayList<>();
            for(String id:items)if(options.contains(id)&&checked[options.indexOf(id)])next.add(id);
            for(int i=0;i<checked.length;i++)if(checked[i]&&!next.contains(options.get(i)))next.add(options.get(i));
            if(next.size()>max||next.isEmpty()){toast("Wybierz od 1 do "+max+" parametrów");return;}
            car.set(key,String.join(",",next));dialog.dismiss();changed();
        });
    }
    boolean supports(Pids.Def d){
        return !online||live()==null||d.size==0||d.id.startsWith("X")||live().supported.contains(Integer.parseInt(d.cmd.substring(2),16));
    }
    void boards(){
        List<String> ids=car.list("boards","1");List<String> names=new ArrayList<>();
        for(String id:ids)names.add(car.s("name."+id,"Pulpit 1"));
        names.add("+ Nowy pulpit");names.add("Zmień nazwę");names.add("Przywróć domyślny układ");if(ids.size()>1)names.add("Usuń bieżący pulpit");
        choose("Pulpity · "+car.name(),names.toArray(new String[0]),i->{
            String active=car.s("active","1");
            if(i<ids.size()){car.set("active",ids.get(i));changed();return;}
            if(i==ids.size()+2){confirm("Domyślny układ","Zastąpi wskaźniki i rozmiary bieżącego pulpitu.","Przywróć",()->{
                SharedPreferences.Editor e=car.p.edit();for(String k:car.p.getAll().keySet())if(k.startsWith(car.boardKey()+"."))e.remove(k);
                e.putString(car.boardKey(),Car.defaults).apply();changed();
            });return;}
            if(i>ids.size()+2){confirm("Usunąć pulpit?",car.s("name."+active,"Pulpit 1"),"Usuń",()->{
                ids.remove(active);car.set("boards",String.join(",",ids));car.set("active",ids.get(0));changed();
            });return;}
            boolean create=i==ids.size();String id=create?UUID.randomUUID().toString():active;
            Form f=new Form(create?"Nowy pulpit":"Zmień nazwę");f.input("n","Nazwa",create?"":car.s("name."+id,"Pulpit 1"));
            f.show(()->{f.require(!f.get("n").isEmpty(),"Podaj nazwę");if(create){ids.add(id);car.set("boards",String.join(",",ids));}
                car.set("name."+id,f.get("n"));car.set("active",id);changed();});
        });
    }
    String style(String id){return car.boardKey()+"."+id+".";}
    void edit(String id,boolean board){
        String tag=style(id);
        List<String> items=car.board();
        Form f=new Form(defs.get(id).name+" · "+defs.get(id).unit);
        if(board){
            f.spinner(tag+"view","Wygląd",VIEWS,car.i(tag+"view",0));
            f.spinner(tag+"size","Rozmiar",new String[]{"Standardowy","Szeroki","Duży"},car.i(tag+"size",0));
            f.input("pos","Pozycja na pulpicie",""+(items.indexOf(id)+1));
            f.check("remove","Usuń z pulpitu",false);
        }
        f.spinner("color."+id,"Kolor",COLORS,car.i("color."+id,0));
        f.hint("Progi dla tego auta. Puste pole wyłącza próg.");
        f.setting("lo."+id,"Minimum","");f.setting("hi."+id,"Maksimum","");
        f.show(()->{
            f.require(f.decimal("lo."+id,-Double.MAX_VALUE)<f.decimal("hi."+id,Double.MAX_VALUE),"Minimum musi być mniejsze od maksimum.");
            if(board){
                int pos=f.number("pos",1,items.size());items.remove(id);
                if(!f.checks.get("remove").isChecked())items.add(pos-1,id);
                car.set(car.boardKey(),String.join(",",items));
                f.inputs.remove("pos");f.checks.remove("remove");
            }
            f.persist();changed();
        });
    }
    void dashboard(){
        if(!online){
            LinearLayout a=section();title(a,car.ready()?car.adapter():"Połącz adapter OBD");
            note(a,car.ready()?car.mode()+"  ·  "+Elm.protocols[car.protocol()]:"Na postoju podłącz adapter do auta i włącz zapłon. Pomiary pojawią się po odpowiedzi ECU.");
            TextView detail=note(a,"");updates.add(()->detail.setText(live()==null?ObdService.last:live().label()));
            LinearLayout r=row(a);button(r,"Adapter",setup::adapter);button(r,"Ustawienia",()->go(8));
        }
        LinearLayout tools=row(body);button(tools,car.s("name."+car.s("active","1"),"Pulpit 1")+"  ▾",this::boards);
        button(tools,"+ Wskaźniki",()->fields(car.boardKey(),"Pulpit",car.board(),36));
        int cols=Math.max(1,Math.min(5,getResources().getConfiguration().screenWidthDp/152)),used=0;
        LinearLayout r=null;
        for(String id:car.board()){
            Pids.Def d=defs.get(id);if(d==null)continue;
            int size=car.i(style(id)+"size",0),span=size==0?1:Math.min(cols,2);
            if(r==null||used+span>cols){
                if(r!=null&&used<cols)r.addView(new Space(this),new LinearLayout.LayoutParams(0,1,cols-used));
                r=row(body);used=0;
            }
            View g=new Meter(this,d,car.i(style(id)+"view",0));int h=size==2?196:132;
            g.setContentDescription(d.name);g.setOnClickListener(v->edit(id,true));g.setFocusable(true);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(h),span);if(used>0)lp.setMarginStart(dp(7));
            r.addView(g,lp);used+=span;updates.add(g::invalidate);
        }
        if(r!=null&&used<cols)r.addView(new Space(this),new LinearLayout.LayoutParams(0,1,cols-used));
        note(body,"Dotknij wskaźnika, aby zmienić wygląd, pozycję lub progi.  ≈  oznacza szacunek. Kreska oznacza brak świeżego odczytu.");
        LinearLayout shortcuts=row(body);button(shortcuts,"Błędy DTC",()->go(4));button(shortcuts,"Rejestrator",()->go(7));
        button(body,"Ustawienia OBD",()->go(8));
    }
    void sensors(){
        LinearLayout c=section();title(c,"Parametry na żywo");
        note(c,online?"Pola zgłoszone przez ECU i obliczenia. Dotknij nazwy, aby ustawić próg.":"Połącz adapter, aby zobaczyć listę parametrów wykrytych w aucie.");
        button(c,"Wybierz parametry pulpitu",()->fields(car.boardKey(),"Pulpit",car.board(),36));
        if(!online)return;
        Set<Integer> raw=new TreeSet<>(live().supported);
        for(Pids.Def d:defs.values()){
            if(!supports(d))continue;
            if(d.cmd.startsWith("01"))raw.remove(Integer.parseInt(d.cmd.substring(2),16));
            LinearLayout line=row(body);line.setPadding(dp(13),dp(10),dp(13),dp(10));line.setMinimumHeight(dp(60));
            action(line,card,()->edit(d.id,false));
            text(line,d.name+"\n"+d.cmd,14,ink,true);
            TextView val=text(line,"",17,color(d.id),true);val.setGravity(Gravity.END);
            updates.add(()->{
                ObdService s=live();Point p=s==null?null:s.value(d.id);
                String v=p==null?"—":p.shown()+"\n"+p.ecu;
                if(!v.contentEquals(val.getText()))val.setText(v);
                val.setTextColor(p!=null&&flag("warnings")&&car.alarm(d.id,p.value)?hue(3):color(d.id));
            });
        }
        for(int i:raw)if(i%32!=0)button(body,"01 "+Frames.hex(i)+" · Odczytaj z ECU",()->send("READ 01"+Frames.hex(i)));
    }
    void graphs(){
        List<String> ids=car.list("graphs",Car.graphs);ids.retainAll(defs.keySet());
        button(body,"Wybierz parametry wykresu",()->fields("graphs","Porównanie",ids,8));
        Meter.Chart chart=new Meter.Chart(this,ids,null);add(body,chart,dp(232));updates.add(chart::invalidate);
        LinearLayout r=row(body);button(r,"−",()->chart.zoom(.67f));button(r,"Teraz",chart::reset);button(r,"+",()->chart.zoom(1.5f));
        note(body,"Przesuwaj wykres palcem. Każda linia ma własną skalę. Statystyki dotyczą widocznego czasu.");
        chart.legend(body,updates);
    }
    void send(String cmd){
        ObdService s=live();if(s==null||!s.connected){toast("Najpierw połącz adapter");return;}
        if(!s.command(cmd))toast("Poczekaj na zakończenie poprzedniego odczytu");
    }
    void diagnostics(){
        LinearLayout c=section();title(c,"Połączenie");TextView status=note(c,"");
        updates.add(()->{ObdService s=live();status.setText(s==null?ObdService.last:s.label()+"\n"+s.details+"\nOstatnia odpowiedź · "+s.latency+" ms");});
        button(c,"Test adaptera i ECU",()->{if(ready())send("INFO");else if(live()!=null&&live().connecting)toast("Trwa test adaptera");else setup.connect();});
        button(c,"Dziennik komunikacji",()->message("Ostatnie 60 odpowiedzi",live()==null?"Brak aktywnego połączenia":live().trace()));
        c=section();title(c,"Diagnostyka");button(c,"Monitory gotowości i MIL",()->send("READY"));button(c,"Wyniki testów · Mode 06",()->send("MON"));
        button(c,"Odczytaj PID lub DID",()->{
            Form f=new Form("Odczyt wszystkich odpowiedzi");f.input("cmd","01 + PID lub 22 + DID","010C");
            f.show("Odczytaj",()->{String cmd=f.get("cmd").toUpperCase(Locale.ROOT);f.require(Pids.readable(cmd),"Wpisz np. 010C lub 22F190");send("READ "+cmd);});
        });
        c=section();title(c,"UDS na CAN");note(c,"Adres · "+car.s("header","")+"  "+(car.s("header","").isEmpty()?"funkcjonalny":"")+"\nDostęp zależy od sterownika i bramy auta.");
        button(c,"Wybierz adres modułu",setup::header);button(c,"Identyfikacja UDS",()->send("ECU"));button(c,"Błędy UDS · 19 02",()->send("UDS"));
    }
    void faults(){
        LinearLayout c=section();title(c,"Błędy i warunki wystąpienia");
        note(c,"Odczyt kontrolki MIL, kodów zapisanych, oczekujących i permanentnych oraz Freeze Frame. Wynik trafi do historii tego auta.");
        btn(c,"Skanuj błędy",true,()->send("SCAN"));button(c,"Historia raportów",()->{journal.sessions=false;go(6);});
        c=section();title(c,"Kasowanie błędów emisji");
        note(c,"Tylko na postoju z włączonym zapłonem i zgaszonym silnikiem. Panel zapisze świeży raport i sprawdzi prędkość oraz obroty.");
        button(c,"Kasuj DTC…",()->{
            ObdService s=live();if(!ready()){toast("Najpierw połącz adapter");return;}
            long session=s.connectionId;
            confirm("Skasować błędy?","Tryb 04 może usunąć kody i Freeze Frame oraz wyzerować gotowość monitorów we wszystkich odpowiadających ECU. Trwałe kody mogą pozostać. Ta operacja jest nieodwracalna.","Potwierdzam kasowanie",()->{
                if(s==live()&&ready()&&s.connectionId==session)send("CLEAR");else toast("Połączenie się zmieniło. Wykonaj ponowny skan.");
            });
        }).setTextColor(day?0xffa52018:0xffff938a);
    }
    void vehicle(){
        LinearLayout c=section();title(c,car.name());
        note(c,car.s("brand","")+" "+car.s("model","")+" "+car.s("year","")+"\n"+car.s("engine","")+" "+car.s("cc","")+" cm³\n"+car.s("fuel","Benzyna")+(car.b("lpg")?" + LPG":"")+"\nVIN profilu · "+car.s("vin","—"));
        if(online&&!live().vin.isEmpty()){
            String vin=live().vin;note(c,"VIN z ECU · "+vin);
            if(!live().test&&!vin.equals(car.s("vin","")))button(c,"Przypisz VIN",()->confirm("Zapisać VIN w profilu?",vin,"Przypisz",()->{car.set("vin",vin);changed();}));
        }
        btn(c,"VIN, sterowniki i kalibracje",true,()->send("INFO"));button(c,"Edytuj dane auta",setup::profile);button(c,"Zmień lub dodaj profil",setup::profiles);
        if(car.b("lpg"))note(c,"OBD silnika może pokazywać benzynę podczas jazdy na LPG. Zasięg wyłączony. Panel nie rozpoznaje automatycznie aktywnego paliwa.");
    }
    void recorder(){
        LinearLayout c=section();title(c,"Zapis sesji");TextView stats=note(c,"");
        rec=btn(c,"Rozpocznij",true,()->{ObdService s=live();send(s!=null&&s.trip>0?"END":"REC");});
        updates.add(()->{
            ObdService s=live();boolean on=s!=null&&s.trip!=0;rec.setText(on?"Zakończ zapis":"Rozpocznij zapis");
            stats.setText((on?"Trwa zapis · "+s.written+" wierszy":"Rejestrator zatrzymany")+"\nOdstęp między zapytaniami od "+car.delay()+" ms");
        });
        button(c,"+ Znacznik",()->{
            if(live()==null||live().trip==0){toast("Najpierw rozpocznij zapis");return;}
            Form f=new Form("Zdarzenie");f.input("n","Opis, np. zmiana na LPG","");f.show("Dodaj",()->send("MARK "+(f.get("n").isEmpty()?"Zdarzenie":f.get("n"))));
        });
        button(c,"Sesje i eksport",()->{journal.sessions=true;go(6);});
        LinearLayout config=section();title(config,"Parametry zapisu");
        button(config,"Wybierz parametry",()->fields("log","Rejestrator",car.recording(),64));
        button(config,"Częstotliwość i timeout",setup::timing);
        List<String> names=new ArrayList<>();for(String k:car.recording())if(defs.containsKey(k))names.add(defs.get(k).name);
        note(config,String.join("  ·  ",names));
    }
}
