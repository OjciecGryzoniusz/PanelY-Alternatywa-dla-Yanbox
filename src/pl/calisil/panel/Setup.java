package pl.calisil.panel;

import android.app.*;
import android.bluetooth.*;
import android.bluetooth.le.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.hardware.usb.*;
import android.os.*;
import android.widget.*;
import java.util.*;
import com.hoho.android.usbserial.driver.UsbSerialDriver;

final class Setup {
    final ObdActivity a;
    Setup(ObdActivity activity){a=activity;}
    Car car(){return a.car;}
    boolean free(){
        if(a.live()==null||!a.live().connected&&!a.live().connecting&&!a.live().closing)return true;
        a.toast("Najpierw rozłącz OBD.");return false;
    }
    void toggle(LinearLayout l,String key,String caption){
        Switch sw=new Switch(a);sw.setText(caption);sw.setMinHeight(a.dp(48));sw.setTextSize(15);
        sw.setTextColor(a.ink);sw.setSwitchPadding(a.dp(10));sw.setChecked(a.flag(key));a.add(l,sw,-2);
        sw.setOnCheckedChangeListener((b,on)->{
            car().global.edit().putBoolean(key,on).apply();
            if(a.live()!=null)a.live().revision++;
        });
    }
    void view(){
        LinearLayout l=a.section();a.title(l,"Adapter i połączenie");
        a.note(l,car().mode()+"  ·  "+car().adapter()+"\n"+Elm.protocols[car().protocol()]);
        a.btn(l,"Wybierz adapter",true,this::adapter);a.button(l,"Protokół i czas odpowiedzi",this::timing);
        a.button(l,"Adres UDS i własne PID-y",this::custom);
        a.button(l,"Stan i test połączenia",()->a.go(3));
        l=a.section();a.title(l,"Samochód");a.button(l,car().name()+"  ▾",this::profiles);
        a.button(l,"Edytuj profil",this::profile);
        toggle(l,"vinAuto","Wybieraj profil według VIN");
        l=a.section();a.title(l,"Automatyzacja");
        toggle(l,"serviceAuto","Uruchom usługę z Panelem Y");
        toggle(l,"panelAuto","Łącz po otwarciu Panelu Y");
        toggle(l,"aaAuto","Łącz po starcie widoku AA");
        toggle(l,"endAuto","Rozłącz po zakończeniu sesji AA");
        toggle(l,"recAuto","Nagrywaj po połączeniu");
        toggle(l,"retry","Ponawiaj po utracie łączności");
        toggle(l,"background","Działaj w tle");
        a.note(l,"Automatyczny start usługi z włączonym tłem uruchamia czuwanie też po starcie systemu. W czasie pracy w tle pamiętaj o poborze prądu przez adapter.");
        a.button(l,"Zatrzymaj tylko usługę OBD",()->{ObdService.stop();a.toast("Zatrzymano OBD");});
        l=a.section();a.title(l,"Wygląd i komunikaty");
        toggle(l,"showStatus","Pokaż stan na ekranie głównym");
        toggle(l,"home","Pokaż wybrane odczyty na głównym");
        a.button(l,"Wybierz odczyty",()->a.fields("home","Ekran główny",car().list("home","0C,05,42"),6));
        toggle(l,"warnings","Ostrzegaj po przekroczeniu progów");
        a.note(l,"Ustaw progi, dotykając wskaźnika. Włącz powiadomienia, aby widzieć stan w tle.");
        a.button(l,"Powiadomienia Androida",()->{try{a.startActivity(new Intent("android.settings.APP_NOTIFICATION_SETTINGS").putExtra("android.provider.extra.APP_PACKAGE",a.getPackageName()));}catch(Exception e){a.toast("Otwórz ustawienia powiadomień Panelu Y");}});
        String[] day={"Automatycznie","Dzień","Noc"};
        a.button(l,"Motyw OBD · "+a.mode,()->a.choose("Motyw",day,i->{car().global.edit().putString("day",day[i]).apply();a.recreate();}));
    }
    void profiles(){
        if(!free())return;
        List<String> ids=Car.ids(a);List<String> names=new ArrayList<>();
        for(String id:ids)names.add((id.equals(car().id)?"✓  ":"")+new Car(a,id).name());
        names.add("+ Nowy profil");names.add("+ Honda Civic VIII · R18A2 + LPG");
        a.choose("Profile pojazdów",names.toArray(new String[0]),i->{
            if(!free())return;
            if(i<ids.size())Car.select(a,ids.get(i));else Car.create(a,i>ids.size());
            a.changed();if(i>=ids.size())profile();
        });
    }
    void profile(){
        ObdActivity.Form f=a.new Form("Dane samochodu");
        f.setting("name","Nazwa",car().name());f.setting("brand","Marka","");f.setting("model","Model","");
        f.setting("year","Rocznik","");f.setting("engine","Silnik","");f.setting("fuel","Paliwo","Benzyna");
        f.setting("cc","Pojemność silnika · cm³","");f.setting("tank","Zbiornik paliwa · l","");
        f.check("lpg","Instalacja LPG",car().b("lpg"));f.setting("vin","VIN","");
        f.hint("Opcjonalne dane do szacowania spalania z MAF. Domyślne wartości dla benzyny bez LPG wynoszą 14,7 i 745 g/l.");
        f.setting("afr","AFR stechiometryczny","");f.setting("density","Gęstość paliwa · g/l","");
        f.show(()->{
            f.require(!f.get("name").isEmpty(),"Podaj nazwę");
            if(!f.get("year").isEmpty())f.number("year",1886,2200);
            for(String key:new String[]{"cc","tank","afr","density"})f.require(f.decimal(key,1)>0,"Podaj wartość dodatnią");
            String vin=f.get("vin").toUpperCase(Locale.ROOT);
            f.require(vin.isEmpty()||Pids.vin(vin),"VIN ma 17 znaków bez I, O i Q");
            for(String id:Car.ids(a))if(!id.equals(car().id)&&!vin.isEmpty())f.require(!new Car(a,id).s("vin","").equals(vin),"VIN jest już przypisany");
            f.inputs.get("vin").setText(vin);f.persist();a.changed();
        });
    }
    void timing(){
        ObdActivity.Form f=a.new Form("Komunikacja");
        f.spinner("protocol","Protokół",Elm.protocols,car().protocol());
        f.setting("interval","Przerwa między zapytaniami · ms","120");f.setting("timeout","Timeout odpowiedzi · ms","2400");
        f.hint("Rzeczywista częstotliwość zależy od liczby PID-ów i opóźnienia adaptera. Protokół i timeout zmienią się po rozłączeniu.");
        f.show(()->{f.number("interval",30,5000);f.number("timeout",500,15000);f.persist();a.changed();});
    }
    void header(){
        ObdActivity.Form f=a.new Form("Adres UDS");
        f.setting("header","Adres żądania CAN · HEX","");
        f.hint("Pozostaw puste dla adresu funkcjonalnego. Wpisuj wyłącznie adres diagnostyczny ze specyfikacji danego modułu.");
        f.show(()->{String v=f.get("header").toUpperCase(Locale.ROOT);f.require(v.isEmpty()||v.matches("[0-7][A-F0-9]{2}|18DA[0-9A-F]{2}F1"),"Wymagany adres CAN 11 lub 29 bitów");
            car().set("header",v);a.changed();});
    }
    void custom(){
        List<String> names=new ArrayList<>(Arrays.asList("Adres żądania UDS","+ Dodaj własny parametr"));
        List<String> ids=car().list("custom","");for(String id:ids)names.add(car().s(id+".name",id));
        a.choose("Dodatkowe odczyty",names.toArray(new String[0]),i->{
            if(i==0){header();return;}
            String id=i==1?"X"+UUID.randomUUID().toString():ids.get(i-2),k=id+".";
            ObdActivity.Form f=a.new Form("Własny parametr");
            f.setting(k+"name","Nazwa","");f.setting(k+"cmd","Żądanie 01xx albo 22xxxx","");f.setting(k+"unit","Jednostka","");
            f.hint("Liczba big-endian × mnożnik + przesunięcie. Bajt 0 to pierwszy bajt danych po PID lub DID.");
            f.setting(k+"pos","Numer bajtu","0");f.setting(k+"size","Długość · bajty","1");f.check(k+"signed","Ze znakiem",car().b(k+"signed"));
            f.setting(k+"factor","Mnożnik","1");f.setting(k+"bias","Przesunięcie","0");
            if(i>1)f.check("remove","Usuń ten parametr",false);
            f.show(()->{
                if(i>1&&f.checks.get("remove").isChecked()){
                    ids.remove(id);car().set("custom",String.join(",",ids));
                    for(String key:car().p.getAll().keySet())if(key.startsWith("board.")||Arrays.asList("graphs","log","home").contains(key)){
                        List<String> list=car().list(key,"");if(list.remove(id))car().set(key,String.join(",",list));
                    }
                }else{
                    f.require(!f.get(k+"name").isEmpty(),"Wpisz nazwę");
                    String cmd=f.get(k+"cmd").toUpperCase(Locale.ROOT);
                    f.require(Pids.readable(cmd),"Tylko odczyt 01 lub 22");f.inputs.get(k+"cmd").setText(cmd);
                    f.number(k+"pos",0,4090);f.number(k+"size",1,4);f.decimal(k+"factor",1);f.decimal(k+"bias",0);
                    f.checks.remove("remove");f.persist();if(!ids.contains(id))ids.add(id);car().set("custom",String.join(",",ids));
                    a.toast("Dodaj parametr do pulpitu, wykresu lub rejestratora");
                }
                a.changed();
            });
        });
    }
    void adapter(){
        if(free())a.choose("Rodzaj połączenia",Car.types,i->{if(i==2)wifi();else if(i==3)usb(false);else find(i);});
    }
    void wifi(){
        ObdActivity.Form f=a.new Form("Wi-Fi / TCP");
        f.hint("Połącz się z siecią adaptera. Użyj adresu z jego instrukcji. 127.0.0.1 oznacza test lokalny.");
        f.setting("ip","Lokalny adres IPv4","192.168.0.10");f.setting("port","Port TCP","35000");
        f.show(()->{f.require(TcpObd.local(f.get("ip")),"Wymagany lokalny adres IPv4");f.number("port",1,65535);
            f.persist();car().set("type",2);a.changed();});
    }
    void usb(boolean again){
        List<UsbSerialDriver> devices=Adapters.usb(a);List<String> labels=new ArrayList<>();
        for(UsbSerialDriver drv:devices)labels.add(drv.getDevice().getDeviceName()+"  ·  "+Adapters.usbKey(drv.getDevice()));
        if(devices.isEmpty()){a.message("USB OTG","Nie wykryto obsługiwanego portu szeregowego. Podłącz adapter ELM327 przez USB OTG i ponów wybór.");return;}
        a.choose("Adapter USB",labels.toArray(new String[0]),i->{
            UsbDevice d=devices.get(i).getDevice();ObdActivity.Form f=a.new Form("Transmisja USB · 8N1");
            f.setting("baud","Prędkość w bodach","38400");f.setting("usbPort","Indeks portu od 0","0");
            f.show(()->{f.number("baud",300,3000000);f.number("usbPort",0,devices.get(i).getPorts().size()-1);f.persist();
                car().set("device3",Adapters.usbKey(d));car().set("label3",labels.get(i));car().set("usbPath",d.getDeviceName());
                car().set("type",3);a.changed();grant(d,again);});
        });
    }
    void grant(UsbDevice d,boolean connect){
        UsbManager manager=a.getSystemService(UsbManager.class);
        if(manager.hasPermission(d)){if(connect)connect();return;}
        Intent reply=new Intent(a,UsbAccess.class).setAction("pl.calisil.panel.USB");
        manager.requestPermission(d,PendingIntent.getBroadcast(a,200,reply,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
        a.toast("Po przyznaniu dostępu wybierz Połącz");
    }
    int want;
    void connect(){
        ObdService s=a.live();
        if(s!=null&&(s.connected||s.connecting||s.closing)){ObdService.stop();return;}
        if(!car().ready()){adapter();return;}
        if(car().i("type",0)<=1&&!Radio.allowed(a)){a.requestPermissions(new String[]{Radio.PERMISSION},502);return;}
        if(car().i("type",0)==3){
            try{
                UsbDevice d=Adapters.selected(a,car()).getDevice();
                if(!a.getSystemService(UsbManager.class).hasPermission(d)){grant(d,false);return;}
            }catch(Exception e){a.toast(ObdActivity.err(e));usb(true);return;}
        }
        stopScan();ObdService.start(a,true);
    }
    void permissions(int code,int[] results){
        if(code!=501&&code!=502)return;
        if(results.length==0)return;
        for(int p:results)if(p!=PackageManager.PERMISSION_GRANTED){a.toast("Brak dostępu do Bluetooth. Możesz wybrać Wi-Fi lub USB.");return;}
        if(code==502)connect();else find(want);
    }
    void find(int type){
        want=type;
        String[] p=Build.VERSION.SDK_INT>=31?new String[]{Radio.PERMISSION,"android.permission.BLUETOOTH_SCAN"}:new String[]{"android.permission.ACCESS_FINE_LOCATION"};
        for(String s:p)if(a.checkSelfPermission(s)!=PackageManager.PERMISSION_GRANTED){
            if(Build.VERSION.SDK_INT<31){
                a.choose("Skanowanie wymaga lokalizacji w Androidzie 9–11",new String[]{"Zezwól na wyszukiwanie","Tylko sparowane lub adres ręczny"},i->{if(i==0)a.requestPermissions(p,501);else devices(type,false);});
            }else a.requestPermissions(p,501);return;
        }
        devices(type,true);
    }
    final Set<String> macs=new LinkedHashSet<>();
    ArrayAdapter<String> rows;
    BroadcastReceiver receiver;BluetoothLeScanner scanner;ScanCallback callback;
    final Runnable timeout=this::stopScan;
    void stopScan(){
        a.ui.removeCallbacks(timeout);
        if(receiver!=null){
            try{a.unregisterReceiver(receiver);Radio.adapter(a).cancelDiscovery();}catch(RuntimeException ignored){}receiver=null;
        }
        if(scanner!=null&&callback!=null)try{scanner.stopScan(callback);}catch(RuntimeException ignored){}
        scanner=null;callback=null;
    }
    void found(BluetoothDevice d){
        if(d==null||!a.available()||macs.size()>=100)return;
        if(macs.add(d.getAddress()))rows.add(Radio.name(d)+"  ·  "+d.getAddress());
    }
    void devices(int type,boolean scan){
        if(!Radio.on(a)){a.toast("Włącz Bluetooth w Androidzie");return;}
        stopScan();macs.clear();rows=new ArrayAdapter<>(a,android.R.layout.simple_list_item_1);rows.add("Wpisz adres ręcznie");
        for(BluetoothDevice d:Radio.paired(a))found(d);
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle(Car.types[type]+(scan?" · skan 15 s":"")).setAdapter(rows,(x,i)->{
            stopScan();String mac=i==0?car().s("device"+type,""):new ArrayList<>(macs).get(i-1);
            ObdActivity.Form f=a.new Form(Car.types[type]);
            f.input("device"+type,"Adres Bluetooth",mac);
            if(type==1){
                f.hint("Puste UUID włączają automatyczny dobór pary UART.");
                f.setting("bleTx","UUID zapisu","");f.setting("bleRx","UUID powiadomień","");
            }
            f.show(()->{
                String addr=f.get("device"+type).toUpperCase(Locale.ROOT);f.require(BluetoothAdapter.checkBluetoothAddress(addr),"Sprawdź adres Bluetooth");
                if(type==1)for(String key:new String[]{"bleTx","bleRx"})if(!f.get(key).isEmpty())UUID.fromString(f.get(key));
                f.persist();car().set("type",type);car().set("device"+type,addr);car().set("label"+type,Radio.name(Radio.adapter(a).getRemoteDevice(addr))+Radio.suffix(addr));a.changed();
            });
        }).setNegativeButton("Wróć",null).create();
        dialog.setOnDismissListener(x->stopScan());dialog.show();
        if(!scan)return;
        try{
            if(type==0){
                receiver=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent intent){found(intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE));}};
                IntentFilter f=new IntentFilter(BluetoothDevice.ACTION_FOUND);
                if(Build.VERSION.SDK_INT>=33)a.registerReceiver(receiver,f,Context.RECEIVER_EXPORTED);else a.registerReceiver(receiver,f);
                if(!Radio.adapter(a).startDiscovery())a.toast("Wyszukiwanie niedostępne. Wybierz sparowane urządzenie.");
            }else{
                scanner=Radio.adapter(a).getBluetoothLeScanner();
                callback=new ScanCallback(){
                    @Override public void onScanResult(int t,ScanResult r){if(callback==this)found(r.getDevice());}
                    @Override public void onScanFailed(int code){a.toast("Błąd skanowania BLE · "+code);}
                };
                scanner.startScan(callback);
            }
            a.ui.postDelayed(timeout,15000);
        }catch(RuntimeException e){stopScan();a.toast("Brak dostępu do wyszukiwania");}
    }
}
