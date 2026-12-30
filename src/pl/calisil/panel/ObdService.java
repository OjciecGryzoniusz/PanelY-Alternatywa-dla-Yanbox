package pl.calisil.panel;

import android.app.*;
import android.content.*;
import android.os.*;
import java.util.*;
import java.util.concurrent.*;
import java.io.IOException;

/** Independent foreground service. Only its worker may transact with the ELM or write a session. */
public final class ObdService extends Service {
    static final String CHANNEL="obd.connection";
    static volatile ObdService current;
    static volatile String last="Rozłączono";
    static volatile int visible;
    static volatile String focus="";
    static volatile boolean browse;
    static volatile String result;
    static final int NOTICE=1073;
    static boolean option(Context c,String key){return Car.settings(c).getBoolean(key,false);}
    static void start(Context c,boolean connect){
        try{c.startForegroundService(new Intent(c,ObdService.class).setAction(connect?"connect":"ready"));}
        catch(RuntimeException e){last="Android nie pozwolił uruchomić OBD. Otwórz Panel Y.";}
    }
    static void drive(Context c,boolean on){
        if(on&&option(c,"aaAuto"))start(c,true);
        if(!on&&option(c,"endAuto"))stop();
    }
    static void visibility(Context c,boolean active){
        visible=Math.max(0,visible+(active?1:-1));
        Link.ui.removeCallbacks(leave);
        if(visible==0)Link.ui.postDelayed(leave,4500);
    }
    static final Runnable leave=()->{
        ObdService s=current;
        if(s!=null && visible==0&&!option(s,"background")&&!(Link.state==Link.ON&&option(s,"aaAuto")))stop();
    };
    static void stop(){ObdService s=current;if(s!=null)s.cancel();}
    static String summary(Context c){
        ObdService s=current;
        StringBuilder text=new StringBuilder();
        if(option(c,"showStatus"))text.append(s==null?last:s.label());
        if(s!=null&&s.connected&&option(c,"home")){
            for(String key:s.car.list("home","0C,05,42")){
                Point p=s.value(key);if(p==null)continue;
                if(text.length()>0)text.append("  ·  ");
                text.append(p.name+" "+p.shown());
            }
        }
        if(s!=null&&!s.warning.isEmpty())text.append("\n⚠ "+s.warning);
        return text.length()>0?text.toString():"Pulpit, diagnostyka i rejestrator";
    }
    volatile Car car;
    volatile Elm.Transport port;
    volatile String state="Usługa gotowa",details="",warning="",vin="",busy="";
    volatile boolean connected,test,closing,connecting;
    volatile Set<Integer> supported=Collections.emptySet();
    volatile long trip,latency,written;
    volatile int revision;
    private Elm elm;
    private final BlockingQueue<String> jobs=new LinkedBlockingQueue<>(20);
    private final Map<String,Point> latest=new ConcurrentHashMap<>();
    private final Map<String,ArrayDeque<Point>> charts=new HashMap<>();
    private final List<Point> buffer=new ArrayList<>();
    private final ArrayDeque<String> trace=new ArrayDeque<>();
    private final Thread worker=new Thread(this::run,"PanelY-OBD");
    private Map<String,Pids.Def> defs;
    private List<String> toLog;
    private long flushed,calculated,noticeTime;
    private int applied=-1,empty;
    private String previousFocus="";
    private boolean previousBrowse;
    private Poller poller;
    private Trip drive;
    private NotificationManager notices;
    @Override public IBinder onBind(Intent intent){return null;}
    @Override public void onCreate(){
        super.onCreate();
        notices=getSystemService(NotificationManager.class);
        notices.createNotificationChannel(new NotificationChannel(CHANNEL,"Diagnostyka OBD",NotificationManager.IMPORTANCE_LOW));
        car=new Car(this);current=this;
        startForeground(NOTICE,notification());worker.start();
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(intent==null||"stop".equals(intent.getAction()))cancel();
        else if("connect".equals(intent.getAction())&&!connected&&!connecting&&!closing){connecting=true;jobs.offer("connect");}
        return START_NOT_STICKY;
    }
    private void cancel(){
        if(closing)return;
        closing=true;state="Rozłączanie";jobs.clear();jobs.offer("stop");
        Elm.Transport t=port;
        if(t!=null)new Thread(t::close,"Zamknij OBD").start();
        else worker.interrupt();
    }
    @Override public void onDestroy(){
        cancel();if(current==this)current=null;
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }
    String label(){return (test?"TEST  ·  ":"")+(!busy.isEmpty()?busy:state)+(trip!=0?"  ·  REC":"");}
    String tag(){return test?"TEST · ":"";}
    private Notification notification(){
        Intent open=new Intent().setClassName(this,getPackageName()+".ObdActivity").addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent back=PendingIntent.getActivity(this,41,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent stop=PendingIntent.getService(this,42,new Intent(this,ObdService.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.ic_gauge).setContentTitle("Panel Y  ·  "+label())
            .setContentText(warning.isEmpty()?car.name():warning).setOngoing(true).setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(back)
            .addAction(new Notification.Action.Builder(null,"Rozłącz OBD",stop).build()).build();
    }
    void notifyState(){
        if(!closing&&current==this)try{notices.notify(NOTICE,notification());}catch(RuntimeException ignored){}
    }
    boolean command(String q){
        if(!connected||closing||!busy.isEmpty())return false;
        if(q.equals("CLEAR")&&!jobs.isEmpty())return false;
        return jobs.offer(q);
    }
    Point value(String id){
        Point p=latest.get(id);
        return !connected||p==null||Math.abs(System.currentTimeMillis()-p.ts)>Math.max(15000,car.delay()*16L)?null:p;
    }
    synchronized List<Point> chart(String id){
        ArrayDeque<Point> rows=charts.get(id);
        return rows==null?Collections.emptyList():new ArrayList<>(rows);
    }
    synchronized String trace(){return String.join("\n",trace);}
    private synchronized void log(String cmd,String reply,long ms){
        latency=ms;
        if(trace.size()>=60)trace.remove();
        trace.add(cmd+" · "+ms+" ms\n"+reply.substring(0,Math.min(reply.length(),1024)));
    }
    private void connect()throws IOException{
        state="Łączenie z adapterem";details="";car=new Car(this);
        test=car.i("type",0)==2&&car.s("ip","").equals("127.0.0.1");
        synchronized(this){trace.clear();charts.clear();}
        notifyState();port=Adapters.build(this,car);if(closing)return;
        port.open();elm=new Elm(port,car.timeout(),this::log);
        elm.adapter(car.protocol());
        details=elm.firmware+" "+elm.chip+"\n"+elm.capabilities;
        state="Adapter działa · szukam ECU";notifyState();
        elm.discover();vin=elm.vin;
        details+="\n"+elm.name+"\nSterowniki · "+String.join(", ",elm.byEcu.keySet())+"   ·   "+elm.supported.size()+" pozycji maski";
        if(!test)car=Car.match(this,car,vin);
        supported=Collections.unmodifiableSet(new TreeSet<>(elm.supported));
        drive=new Trip();empty=0;calculated=0;applied=-1;revision++;plan();
        connected=true;connecting=false;state="ECU połączone";notifyState();
        if(option(this,"recAuto"))record(true);
    }
    private void plan(){
        int v=revision;
        String active=focus;boolean list=browse;
        if(applied==v&&previousFocus.equals(active)&&previousBrowse==list)return;
        defs=car.defs();toLog=car.recording();
        Set<String> keys=new LinkedHashSet<>(active.isEmpty()?car.board():Arrays.asList(active.split(",")));
        if(trip>0)keys.addAll(toLog);
        if(option(this,"home"))keys.addAll(car.list("home","0C,05,42"));
        if(option(this,"warnings"))for(String id:defs.keySet())if(!car.s("lo."+id,"").isEmpty()||!car.s("hi."+id,"").isEmpty())keys.add(id);
        poller=new Poller(defs,supported,keys,list);
        previousFocus=active;previousBrowse=list;applied=v;
    }
    private void sample(Pids.Def d,Double v,String ecu,boolean estimate){
        if(v==null||!Double.isFinite(v)){latest.remove(d.id);return;}
        Point p=new Point(System.currentTimeMillis(),d.id,d.name,d.unit,v,ecu,estimate,"");
        latest.put(d.id,p);
        synchronized(this){
            ArrayDeque<Point> rows=charts.computeIfAbsent(d.id,k->new ArrayDeque<>());
            if(rows.size()>=240)rows.remove();
            rows.add(p);
        }
        if(trip>0&&toLog.contains(d.id))buffer.add(p);
    }
    private void read(String cmd)throws IOException{
        if(cmd.equals("ATRV")){
            Double v=elm.voltage();sample(defs.get(cmd),v,"ELM",false);
            if(v==null)poller.missed(cmd,SystemClock.elapsedRealtime());return;
        }
        Frames f=cmd.startsWith("22")?elm.uds(car.s("header",""),cmd):elm.read(cmd);
        if(f.packets.isEmpty()){
            poller.missed(cmd,SystemClock.elapsedRealtime());
            if(cmd.startsWith("01")&&++empty>=4)checkEcu();
        }else empty=0;
        for(Pids.Def d:poller.byCmd.get(cmd)){
            Double value=null;String source="";
            for(Frames.Packet p:f.packets){
                Double x=d.decode(p.data);
                if(x!=null&&(value==null||p.ecu.compareTo(source)<0)){value=x;source=p.ecu;}
            }
            sample(d,value,source,false);
        }
    }
    private void checkEcu()throws IOException{
        if(elm.read("0100").packets.isEmpty())throw new IOException("Utracono ECU");
        empty=0;
    }
    private void calculate(long now){
        if(now-calculated<850)return;
        calculated=now;
        Map<String,Double> fresh=new HashMap<>();
        long wall=System.currentTimeMillis();
        for(Point p:latest.values())if(!p.estimated&&Math.abs(wall-p.ts)<=5000)fresh.put(p.id,p.value);
        Map<String,Double> values=drive.values(now,fresh,car.b("lpg")?0:car.num("tank",0),car.afr(),car.density());
        for(Pids.Def d:Pids.all.values())if(d.size==0&&!d.id.equals("ATRV"))sample(d,values.get(d.id),"≈",true);
        String msg="";
        if(option(this,"warnings"))for(Point p:latest.values())if(value(p.id)!=null&&car.alarm(p.id,p.value)){msg=p.name+"  "+p.shown();break;}
        if(!msg.equals(warning)){warning=msg;if(now-noticeTime>3000||msg.isEmpty()){notifyState();noticeTime=now;}}
    }
    private void flush(){
        if(!buffer.isEmpty()){Records.get(this).save(trip,buffer);written+=buffer.size();buffer.clear();}
        flushed=SystemClock.elapsedRealtime();
    }
    private void record(boolean on){
        if(on&&trip==0){
            if(car.recording().isEmpty()){result="Wybierz przynajmniej jeden parametr zapisu.";return;}
            trip=Records.get(this).start(car,tag()+car.name(),car.mode()+" · "+elm.name+" · "+String.join(", ",car.recording()));
            written=0;flushed=0;
        }else if(!on&&trip!=0){flush();Records.get(this).closeTrip(trip);trip=0;}
        revision++;notifyState();
    }
    private void disconnect(){
        connected=false;busy="";latest.clear();warning="";jobs.clear();
        try{if(port!=null)port.close();}finally{port=null;}
        try{if(trip!=0)record(false);}catch(RuntimeException e){result="Błąd zapisu sesji · "+e.getMessage();buffer.clear();trip=0;}
    }

    private void run(){
        int delay=2;String error="Rozłączono";long heartbeat=0;
        try{
            while(!closing){
                try{
                    if(!connected){
                        if(!connecting&&!"connect".equals(jobs.take()))continue;
                        jobs.remove("connect");if(closing)break;
                        connect();heartbeat=SystemClock.elapsedRealtime();delay=2;continue;
                    }
                    int pause=Math.max(car.delay(),(int)Math.min(800,latency/3));
                    if(visible==0&&trip==0)pause=Math.max(500,pause);
                    String q=jobs.poll(pause,TimeUnit.MILLISECONDS);
                    if(closing)break;
                    if(q!=null)execute(q);
                    else{
                        plan();
                        String cmd=poller.next(SystemClock.elapsedRealtime());
                        if(cmd!=null)read(cmd);
                        if(SystemClock.elapsedRealtime()-heartbeat>15000){
                            heartbeat=SystemClock.elapsedRealtime();checkEcu();
                        }
                        calculate(SystemClock.elapsedRealtime());
                    }
                    if(trip>0&&(buffer.size()>64||SystemClock.elapsedRealtime()-flushed>1500))flush();
                }catch(IOException|RuntimeException ex){
                    if(closing)break;
                    error=tag()+(ex.getMessage()==null?"Nie można połączyć":ex.getMessage());
                    if(!busy.isEmpty())result=busy+" · przerwano\n"+error+"\nSprawdź stan ECU. Operacja nie będzie powtórzona.";
                    disconnect();
                    if(!option(this,"retry")||!car.ready()||!(ex instanceof IOException))break;
                    connecting=true;state=error+" · kolejna próba za "+delay+" s";notifyState();
                    jobs.poll(delay,TimeUnit.SECONDS);delay=Math.min(30,delay*2);
                }
            }
        }catch(InterruptedException ignored){Thread.currentThread().interrupt();}
        finally{
            boolean stopped=closing;closing=true;disconnect();
            if(current==this){last=stopped?"Rozłączono":error;stopSelf();}
        }
    }
    private void execute(String q)throws IOException{
        if(q.equals("REC")||q.equals("END")){record(q.equals("REC"));return;}
        if(q.startsWith("MARK ")){if(trip>0){buffer.add(Point.marker(q.substring(5)));flush();}return;}
        Diagnostics d=new Diagnostics(elm);
        String title,body;
        busy="Odczyt ECU…";notifyState();
        switch(q){
            case "SCAN":title="Błędy DTC i Freeze Frame";body=d.scan();break;
            case "INFO":title="Identyfikacja pojazdu";body=d.info();break;
            case "READY":title="Stan monitorów";body=d.readiness();break;
            case "MON":title="Wyniki Mode 06";body=d.monitors();break;
            case "UDS":case "ECU":
                title=q.equals("UDS")?"Błędy UDS":"Dane modułu UDS";
                body=d.module(car.s("header",""),q.equals("UDS"));break;
            case "CLEAR":
                busy="Raport przed kasowaniem";String report=d.scan();
                long saved=Records.get(this).report(car,tag()+busy,report);
                title="Kasowanie DTC";
                if(!d.complete||!d.stored||d.codes==0)body="Pominięto · brak pełnego skanu lub kodów do skasowania.";
                else if(!d.stopped()||closing||visible==0)body="Pominięto · wymagany widoczny Panel, zerowa prędkość i wyłączony silnik potwierdzone przez ECU.";
                else {
                    busy="Kasowanie DTC · 04";
                    Frames ack=elm.clearAfterReport(saved,true);
                    body=ack.bad||ack.packets.isEmpty()?"Nie potwierdzono operacji · "+ack.issue():"Otrzymano 44. Wykonaj ponowny skan.";
                }
                body+="\nRaport przed operacją #"+saved;break;
            default:
                if(!q.startsWith("READ ")||!Pids.readable(q.substring(5))){busy="";return;}
                String cmd=q.substring(5);title="Odczyt "+cmd;
                Frames f=cmd.startsWith("22")?elm.uds(car.s("header",""),cmd):elm.read(cmd);
                if(f.packets.isEmpty()||f.bad)d.line(f.issue());
                for(Frames.Packet p:f.packets){
                    d.line(p.ecu+" · "+Frames.hex(p.data));
                    if(cmd.startsWith("01"))d.line(Diagnostics.format(cmd.substring(2),p.data));
                    for(Pids.Def def:defs.values())if(def.id.startsWith("X")&&def.cmd.equals(cmd)){
                        Double v=def.decode(p.data);if(v!=null)d.line(def.name+" · "+Pids.fmt(v)+" "+def.unit);
                    }
                }
                body=d.out.toString();
        }
        Records.get(this).report(car,tag()+title,body);
        result=tag()+title+"\n\n"+body;busy="";notifyState();
    }
}
