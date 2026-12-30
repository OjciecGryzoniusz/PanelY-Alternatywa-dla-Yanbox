package pl.calisil.panel;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import android.bluetooth.BluetoothDevice;
import rikka.shizuku.Shizuku;

public class Panel extends Activity {
    private static final int PAPER=0xfff6f7fa, MUTED=0xffb7bec9, BASE=0xff0f1217,
        INK=0xff11151b, SURFACE=0xff1d222b, WARN=0xffffbd91;
    private static final int NONE=-1;
    private int accent, wanted=NONE, wallRequest;
    private boolean resumed, auto, asked, policyWaiting, aboutNext, updating;
    private Target target;
    private ScrollView scroll;
    private TextView status,title,detail,action,open,diagnostic,delayLabel,dynamicHint,audioHint;
    private Switch silence,popup,dynamic,charge;
    private TextView chargeHint,returnHint,grant,summary,permissionButton;
    private boolean powerNext,rescueNext,manualAfterGrant,chargerAfterGrant;
    private static final String[] PAGES={"Ustawienia","Automatyka","Ekran","Podczas jazdy","Wygląd","Szybkie ustawienia","Aktualizacje"};
    private static final int AUTOMATION=1, SCREEN=2, DRIVE=3, LOOK=4, QUICK=5, RELEASES=6;
    private static final int BT_REQUEST=43;
    private int section, taps, selecting=-1;
    private boolean screenWaiting, pickNext, rats, forceRequested;
    private TextView ruleButton, radioButton, graceButton, forceHint, screenHint, writeGrant, updateMessage,
            checkButton, releaseButton, updateBanner, autoSummary, screenSummary, releaseSummary;
    private Switch force;
    private final Shizuku.OnBinderReceivedListener binderReady=this::render;
    private final Shizuku.OnBinderDeadListener binderLost=this::render;
    private final Shizuku.OnRequestPermissionResultListener bridgeResult=(request,result)->{
        if(request!=StopBridge.REQUEST || !forceRequested) return;
        forceRequested=false;
        boolean granted=result==PackageManager.PERMISSION_GRANTED && StopBridge.permitted();
        prefs().edit().putBoolean("force.stop",granted).apply();
        if(!granted) toast("Nie przyznano dostępu. Panel rozłączy tylko widok AA.");
        render();
    };
    private boolean ratsOn() { return prefs().getBoolean("ratsUnlocked",false) && prefs().getBoolean("rats",false); }
    private void logoTapped() {
        if(++taps<7) return;
        taps=0;
        boolean on=!ratsOn();
        prefs().edit().putBoolean("ratsUnlocked",true).putBoolean("rats",on).apply();
        if(about!=null) about.dismiss();
        retheme();
        toast(on?"Szczurki na pokładzie! Tło znajdziesz w ustawieniach wyglądu.":"Szczurki wróciły do norki.");
    }
    private boolean settings() { return this instanceof Options; }
    private SeekBar delay;
    private AlertDialog about;
    private String error;
    private final Runnable observer=this::render;
    private final Runnable deliver=()->{
        if (!resumed || isFinishing() || (about!=null && about.isShowing())) return;
        if (wanted==Link.ON && Link.state==Link.READY) {
            Link.firstLaunch(this,new Target(this));
        } else if (wanted==Link.ON && Link.readyToOpen() && Link.allowedToFinish(this)) {
            wanted=NONE;
            openY(true);
        } else if (wanted==Link.OFF && Link.state==Link.OFF) {
            wanted=NONE;
            openY(false);
        }
    };
    private SharedPreferences prefs() { return Palette.prefs(this); }
    private boolean accepted() { return target.version!=null && target.version.equals(prefs().getString("accepted","")); }
    private boolean showOnStart() { return prefs().getBoolean("showAbout",true); }
    private boolean launchFromIcon(Intent i) {
        return !settings() && !(this instanceof SwitchPanel) && (Intent.ACTION_MAIN.equals(i.getAction()) || i.getAction()==null);
    }
    private int dp(int d) { return Math.round(d*getResources().getDisplayMetrics().density); }
    private LinearLayout box(boolean horizontal) {
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(horizontal ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        if (horizontal) l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    private GradientDrawable shape(int color,int r) {
        GradientDrawable g=new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(r)); return g;
    }
    private void add(LinearLayout parent,View child,int w,int h,int top,float weight) {
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(w,h,weight);
        lp.topMargin=dp(top);
        parent.addView(child,lp);
    }
    private void add(LinearLayout parent,View child,int top) { add(parent,child,-1,-2,top,0); }
    private TextView label(String t,int c,int size,boolean strong) {
        TextView v=new TextView(this);
        v.setText(t); v.setTextColor(c); v.setTextSize(size); v.setIncludeFontPadding(false);
        v.setLineSpacing(dp(2),1);
        if (strong) v.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        return v;
    }
    private TextView text(LinearLayout parent,String t,int c,int size,boolean strong,int top) {
        TextView v=label(t,c,size,strong); add(parent,v,top); return v;
    }
    private TextView button(LinearLayout parent,String t,boolean primary,int top,Runnable task) {
        Button b=new Button(this);
        b.setAllCaps(false); b.setText(t); b.setTextSize(16); b.setLetterSpacing(0);
        b.setTextColor(primary?INK:accent); b.setGravity(Gravity.CENTER);
        b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        b.setPadding(dp(9),dp(10),dp(9),dp(10));
        b.setMinHeight(dp(48)); b.setMinimumHeight(dp(48)); b.setStateListAnimator(null);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),
                shape(primary?accent:Palette.mix(SURFACE,accent,8),14),null));
        b.setOnClickListener(v->task.run()); add(parent,b,top); return b;
    }
    private LinearLayout card(LinearLayout parent,int bg,int top) {
        LinearLayout c=box(false); c.setBackground(shape(rats?(bg&0xffffff)|0xd9000000:bg,21)); c.setPadding(dp(16),dp(15),dp(16),dp(16));
        add(parent,c,top); return c;
    }
    private void line(LinearLayout parent) {
        View divider=new View(this); divider.setBackgroundColor(0x22ffffff);
        add(parent,divider,-1,dp(1),15,0);
    }
    private void heading(LinearLayout parent) {
        LinearLayout row=box(true);
        if(rats) row.setBackground(shape(0xcf0f1217,21));
        ImageView mark=new ImageView(this);
        mark.setImageResource(R.drawable.ic_gauge); mark.setColorFilter(INK);
        mark.setBackground(shape(accent,24)); mark.setPadding(dp(7),dp(7),dp(7),dp(7));
        mark.setContentDescription("Logo Panelu Y");
        mark.setOnClickListener(v->logoTapped());
        mark.setFocusable(true);
        add(row,mark,dp(39),dp(39),0,0);
        TextView name=label("Panel Y",PAPER,25,true);
        name.setPadding(dp(11),0,0,0);
        add(row,name,0,-2,0,1);
        TextView ver=label("3.0 α1",accent,13,true);
        ver.setBackground(shape(Palette.mix(SURFACE,accent,12),11));
        ver.setPadding(dp(11),dp(5),dp(11),dp(5));
        add(row,ver,-2,-2,0,0);
        add(parent,row,0);
    }
    private Switch toggle(LinearLayout parent,String name,boolean value,int margin,CompoundButton.OnCheckedChangeListener callback) {
        Switch s=new Switch(this);
        s.setText(name); s.setTextSize(16); s.setTextColor(PAPER);
        s.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        s.setSwitchPadding(dp(10)); s.setGravity(Gravity.CENTER_VERTICAL); s.setMinHeight(dp(48));
        int[][] states={{android.R.attr.state_checked},{}};
        s.setThumbTintList(new ColorStateList(states,new int[]{accent,0xffced4dd}));
        s.setTrackTintList(new ColorStateList(states,new int[]{Palette.mix(SURFACE,accent,46),0xff575e69}));
        s.setChecked(value); s.setOnCheckedChangeListener((b,on)->{if (!updating) callback.onCheckedChanged(b,on);});
        add(parent,s,margin); return s;
    }
    private void makeUi() {
        int position=scroll==null ? 0 : scroll.getScrollY();
        accent=Palette.accent(this);
        getWindow().setStatusBarColor(BASE); getWindow().setNavigationBarColor(BASE);
        scroll=new ScrollView(this);
        scroll.setFillViewport(true);
        rats=ratsOn();
        if(rats) scroll.setBackground(new RatBackground(getResources(),BASE,accent));
        else scroll.setBackgroundColor(BASE);
        scroll.setOnApplyWindowInsetsListener((v,insets)->{
            v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
        LinearLayout root=box(false);
        int space=Math.max(dp(17),(getResources().getDisplayMetrics().widthPixels-dp(520))/2);
        root.setPadding(space,dp(20),space,dp(25));
        scroll.addView(root,new ScrollView.LayoutParams(-1,-2));
        if (settings()) makeOptions(root);
        else makeMain(root);
        setContentView(scroll);
        if (position>0) scroll.post(()->scroll.scrollTo(0,position));
    }
    private void makeMain(LinearLayout root) {
        heading(root);
        LinearLayout main=card(root,Palette.mix(SURFACE,accent,5),18);
        status=text(main,"",accent,12,true,0); status.setLetterSpacing(.1f);
        title=text(main,"",PAPER,24,true,6);
        detail=text(main,"",MUTED,14,false,7);
        action=button(main,"Włącz widok AA",true,16,this::toggleDrive);
        open=button(main,"Otwórz Yanosika",false,9,()->{
            if (Link.state!=Link.ON && Link.state!=Link.OFF) { wanted=NONE; Link.end(); }
            else openY(Link.pending());
        });
        LinearLayout shortcuts=card(root,SURFACE,15);
        text(shortcuts,"Konfiguracja",PAPER,18,true,0);
        summary=text(shortcuts,"",MUTED,14,false,8);
        button(shortcuts,"Ustawienia",false,14,()->startActivity(new Intent(this,Options.class)));
        permissionButton=button(root,"Zezwól na automatyczny powrót",false,12,()->overlay(false,false));
        updateBanner=button(root,"",false,12,()->page(RELEASES));
        updateBanner.setVisibility(View.GONE);
        obdHint=entry(root,"Dane OBD2",ObdService.summary(this),this::obd,14);
        TextView foot=text(root,"Zmieniaj widok na postoju. Po starcie sprawdź GPS i dźwięk w Yanosiku.",MUTED,14,false,16);
        if(rats) {
            foot.setPadding(dp(9),dp(7),dp(9),dp(7));
            foot.setBackground(shape(0xe60f1217,12));
            root.setPadding(root.getPaddingLeft(),dp(20),root.getPaddingRight(),dp(96));
        }
    }
    private TextView obdHint;
    private final Runnable obdUpdate=new Runnable(){
        public void run(){
            if(!resumed||obdHint==null)return;
            String s=ObdService.summary(Panel.this);
            if(!s.contentEquals(obdHint.getText()))obdHint.setText(s);
            Link.ui.postDelayed(this,1200);
        }
    };
    private void obd() {
        startActivity(new Intent().setClassName(this,getPackageName()+".ObdActivity"));
    }
    private TextView entry(LinearLayout parent,String name,String hint,Runnable select,int top) {
        LinearLayout row=box(true);
        row.setPadding(dp(16),dp(13),dp(14),dp(13));
        row.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),
                shape(rats?0xd91d222b:SURFACE,18),null));
        LinearLayout content=box(false);
        text(content,name,PAPER,17,true,0);
        TextView sub=text(content,hint,MUTED,14,false,4);
        add(row,content,0,-2,0,1);
        TextView chevron=label("›",accent,28,true); chevron.setGravity(Gravity.CENTER);
        chevron.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        add(row,chevron,dp(22),-2,0,0);
        row.setFocusable(true);
        row.setOnClickListener(v->select.run());
        add(parent,row,top);
        return sub;
    }
    private void page(int index) {
        startActivity(new Intent(this,Options.class).putExtra("section",index));
    }
    private void menu(LinearLayout root) {
        autoSummary=entry(root,PAGES[AUTOMATION],"",()->page(AUTOMATION),17);
        screenSummary=entry(root,PAGES[SCREEN],"",()->page(SCREEN),10);
        entry(root,PAGES[DRIVE],"Czas na start i wyciszenie telefonu",()->page(DRIVE),10);
        entry(root,PAGES[LOOK],"Motyw, kolory i opis projektu",()->page(LOOK),10);
        entry(root,PAGES[QUICK],"Kafelek Yanosik AA",()->page(QUICK),10);
        releaseSummary=entry(root,PAGES[RELEASES],"",()->page(RELEASES),10);
    }
    private void makeOptions(LinearLayout root) {
        LinearLayout row=box(true);
        if(rats) row.setBackground(shape(0xcf0f1217,15));
        TextView back=label("‹",accent,33,true);
        back.setContentDescription(section==0?"Wróć do panelu":"Wróć do ustawień");
        back.setGravity(Gravity.CENTER);
        back.setBackground(shape(Palette.mix(SURFACE,accent,7),14));
        back.setOnClickListener(v->finish());
        add(row,back,dp(48),dp(48),0,0);
        TextView h=label(PAGES[section],PAPER,section==QUICK?22:25,true);
        h.setPadding(dp(13),0,0,0); add(row,h,0,-2,0,1);
        add(root,row,0);
        switch(section) {
            case AUTOMATION: automation(root); break;
            case SCREEN: display(root); break;
            case DRIVE: driving(root); break;
            case LOOK: appearance(root); break;
            case QUICK: quickSettings(root); break;
            case RELEASES: releases(root); break;
            default: menu(root);
        }
    }
    private void automation(LinearLayout root) {
        LinearLayout automation=card(root,SURFACE,17);
        charge=toggle(automation,"Włącz automatykę",PowerWatch.enabled(this),0,(v,on)->changePower(on));
        chargeHint=text(automation,"",accent,14,true,2);
        line(automation);
        text(automation,"Uruchom widok AA po podłączeniu",PAPER,15,true,14);
        ruleButton=button(automation,"",false,10,()->choice("Warunek startu",DriveRules.MODES,
                PowerWatch.mode(this),m->{
                    if(m==DriveRules.CABLE) storeRule(m,null);
                    else pickRadio(m);
                }));
        radioButton=button(automation,"",false,7,()->pickRadio(PowerWatch.mode(this)));
        text(automation,"Po utracie połączenia",PAPER,15,true,16);
        graceButton=button(automation,"",false,10,()->number("Opóźnienie w sekundach",0,120,
                PowerWatch.delay(this),n->{
                    prefs().edit().putInt("grace",n).apply(); render();
                }));
        text(automation,"Powrót połączenia anuluje odliczanie. Sesję uruchomioną ręcznie kończysz sam.",MUTED,14,false,9);
        if (Build.VERSION.SDK_INT>=29) {
            line(automation);
            text(automation,"Powrót do Yanosika",PAPER,16,true,14);
            returnHint=text(automation,"",MUTED,14,false,5);
            grant=button(automation,"Zezwól na powrót",false,10,()->overlay(false,false));
        }
        LinearLayout stop=card(root,SURFACE,13);
        force=toggle(stop,"Zamknij też Yanosika",StopBridge.enabled(this),0,(v,on)->requestStop(on));
        text(stop,"Po automatycznym rozłączeniu wymuś zatrzymanie aplikacji. To przerywa trasę i ostrzeżenia.",MUTED,14,false,2);
        forceHint=text(stop,"",accent,14,true,9);
        text(stop,"Tylko ta opcja wymaga Shevery (zalecane) lub Shizuku. Uruchom usługę, włącz przełącznik i zezwól Panelowi Y na dostęp.",MUTED,14,false,8);
        button(stop,"Konfiguracja Shevery",false,11,()->web("https://hmndev-tech.github.io/shevery/#setup"));
        button(stop,"Konfiguracja Shizuku",false,8,()->web("https://shizuku.rikka.app/guide/setup/"));
    }
    private void quickSettings(LinearLayout root) {
        LinearLayout quick=card(root,SURFACE,10);
        text(quick,"Kafelek Yanosik AA",PAPER,16,true,0);
        if (Build.VERSION.SDK_INT>=33) {
            text(quick,"Jednym dotknięciem przełączysz mapę i zgłoszenia.",MUTED,14,false,6);
            button(quick,"Dodaj kafelek",false,12,this::requestTile);
        } else {
            text(quick,"Rozwiń pasek dwa razy. Dotknij ołówka i przeciągnij „Yanosik AA” do aktywnych kafelków.",MUTED,14,false,6);
        }
    }
    private void driving(LinearLayout root) {
        LinearLayout drive=card(root,SURFACE,10);
        silence=toggle(drive,"Wycisz telefon",Quiet.enabled(this),0,(v,on)->changeSound(on));
        audioHint=text(drive,"",MUTED,14,false,0);
        line(drive);
        LinearLayout timed=box(true);
        add(timed,label("Czas na start Yanosika",PAPER,16,true),0,-2,0,1);
        delayLabel=label("",accent,16,true); add(timed,delayLabel,-2,-2,0,0);
        add(drive,timed,16);
        delay=new SeekBar(this);
        delay.setMax(12); delay.setProgress(Link.seconds(this)/2);
        delay.setThumbTintList(ColorStateList.valueOf(accent));
        delay.setProgressTintList(ColorStateList.valueOf(accent));
        delay.setContentDescription("Czas na start Yanosika w krokach po 2 sekundy");
        delay.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s,int i,boolean user) {
                if (user) {
                    prefs().edit().putInt("seconds",i*2).apply();
                    render();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { }
        });
        add(drive,delay,-1,dp(44),1,0);
        text(drive,"Jeśli zostaje mapa, wydłuż czas. Przy 0 s Panel pomija wstępne otwarcie.",MUTED,14,false,0);
    }
    private void appearance(LinearLayout root) {
        LinearLayout colors=card(root,SURFACE,10);
        dynamic=toggle(colors,"Kolory dynamiczne",Palette.dynamic(this),0,(v,on)->{
            prefs().edit().putBoolean("dynamic",on).apply();
            retheme(); refreshWallpaper();
        });
        dynamicHint=text(colors,"",MUTED,14,false,0);
        LinearLayout swatches=box(true); add(colors,swatches,12);
        for (int i=0;i<Palette.ACCENTS.length;i++) {
            final int choice=i;
            int color=Palette.ACCENTS[i];
            boolean selected=!Palette.dynamic(this) && i==Palette.choice(this);
            LinearLayout chip=box(false);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(1),dp(8),dp(1),dp(8));
            GradientDrawable bg=shape(selected ? Palette.mix(SURFACE,color,14) : 0xff161b22,13);
            if (selected) bg.setStroke(dp(1),color);
            chip.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),bg,null));
            TextView dot=label(selected?"✓":"",INK,16,true); dot.setGravity(Gravity.CENTER);
            dot.setBackground(shape(color,16)); add(chip,dot,dp(24),dp(24),0,0);
            TextView name=text(chip,Palette.NAMES[i],selected?color:PAPER,13,true,5);
            name.setGravity(Gravity.CENTER);
            chip.setFocusable(true); chip.setSelected(selected);
            chip.setContentDescription("Motyw "+Palette.NAMES[i]+(selected?", wybrany":""));
            chip.setOnClickListener(v->{
                prefs().edit().putInt("theme",choice).putBoolean("dynamic",false).apply();
                wallRequest++; retheme();
            });
            add(swatches,chip,0,-2,0,1);
            if (i<Palette.ACCENTS.length-1) add(swatches,new View(this),dp(6),dp(1),0,0);
        }
        line(colors);
        if(prefs().getBoolean("ratsUnlocked",false)) {
            toggle(colors,"Kontury szczurków",rats,6,(v,on)->{
                prefs().edit().putBoolean("rats",on).apply(); retheme();
            });
            text(colors,"Kolor konturów zmienia się razem z motywem.",MUTED,14,false,0);
            line(colors);
        }
        popup=toggle(colors,"Pokaż opis przy starcie",showOnStart(),8,
                (v,on)->prefs().edit().putBoolean("showAbout",on).apply());
        button(colors,"O projekcie i wsparciu",false,5,this::showAbout);
        diagnostic=text(root,"",0xff9fa9b7,12,false,19);
        diagnostic.setTextIsSelectable(true);
        if(rats) {
            diagnostic.setPadding(dp(7),dp(6),dp(7),dp(6));
            diagnostic.setBackground(shape(0xe60f1217,9));
        }
    }
    private void retheme() { makeUi(); render(); }
    private void refreshWallpaper() {
        final int request=++wallRequest;
        if (Build.VERSION.SDK_INT>=31 || !Palette.dynamic(this)) return;
        Context c=getApplicationContext();
        new Thread(()->{
            Integer shade=Palette.wallpaper(c);
            Link.ui.post(()->{
                if (request!=wallRequest || !resumed || !Palette.dynamic(this)) return;
                if (shade!=null) prefs().edit().putInt("wallColor",shade).apply();
                else prefs().edit().remove("wallColor").apply();
                if (Palette.accent(this)!=accent) retheme();
                if (shade==null && dynamicHint!=null) dynamicHint.setText("Brak palety tapety. Używam zapisanego motywu.");
            });
        },"Accent").start();
    }
    private void showAbout() {
        if (isFinishing() || (about!=null && about.isShowing())) return;
        ScrollView sv=new ScrollView(this);
        LinearLayout body=box(false);
        body.setPadding(dp(20),dp(21),dp(20),dp(20));
        sv.addView(body); heading(body);
        text(body,"Autor  ·  "+getString(R.string.project_author),accent,16,true,20);
        text(body,"Jedno dotknięcie kafelka „Yanosik AA” otwiera widok zgłoszeń na telefonie. Drugie przywraca zwykły widok.",PAPER,16,false,10);
        text(body,"Niezależny dodatek inspirowany YANBOX-em. Wymaga osobno zainstalowanego Yanosika.",MUTED,14,false,10);
        line(body);
        text(body,"Wsparcie projektu",PAPER,17,true,16);
        String url=getString(R.string.paypal_url).trim();
        if (url.matches("https://(www[.])?paypal[.]me/[A-Za-z0-9._-]+/?")) {
            button(body,"Wesprzyj przez PayPal",false,9,()->{
                try { startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url))); }
                catch (RuntimeException e) { toast("Nie udało się otworzyć przeglądarki."); }
            });
        } else text(body,"PayPal  ·  wkrótce",MUTED,15,false,6);
        line(body);
        toggle(body,"Nie pokazuj ponownie",!showOnStart(),7,(v,hide)->{
            prefs().edit().putBoolean("showAbout",!hide).apply();
            updating=true; if (popup!=null) popup.setChecked(!hide); updating=false;
        });
        button(body,settings()?"Wróć do ustawień":"Przejdź do panelu",true,9,()->about.dismiss());
        about=new AlertDialog.Builder(this).setView(sv).create();
        about.setOnDismissListener(d->{about=null;render();});
        about.show();
        Window w=about.getWindow();
        if (w!=null) {
            w.setBackgroundDrawable(shape(SURFACE,23)); w.setDimAmount(.75f);
            w.setLayout(Math.min(dp(422),getResources().getDisplayMetrics().widthPixels-dp(36)),-2);
        }
    }
    private void toast(String message) { Toast.makeText(this,message,Toast.LENGTH_LONG).show(); }
    private void requestTile() {
        if (Build.VERSION.SDK_INT<33) return;
        try {
            getSystemService(StatusBarManager.class).requestAddTileService(
                new ComponentName(this,Quick.class),"Yanosik AA",Icon.createWithResource(this,R.drawable.ic_gauge),
                getMainExecutor(),r->{
                    if (r==StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ||
                        r==StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED)
                        toast("Kafelek jest w szybkich ustawieniach.");
                    else toast("Możesz też dodać kafelek ręcznie, edytując szybkie ustawienia.");
                });
        } catch (RuntimeException e) { toast("Dodaj kafelek ręcznie w szybkich ustawieniach."); }
    }
    private void changeSound(boolean on) {
        if (on && !Quiet.allowed(this)) {
            updating=true; silence.setChecked(false); updating=false;
            new AlertDialog.Builder(this).setTitle("Wyciszyć także ostrzeżenia?")
                .setMessage("Panel włączy tryb Nie przeszkadzać na czas połączenia. Możesz nie usłyszeć Yanosika, połączeń przychodzących ani alarmów. Aby włączyć tę opcję, przyznaj Panelowi Y dostęp w ustawieniach Androida.")
                .setNegativeButton("Anuluj",null).setPositiveButton("Otwórz ustawienia",(d,k)->{
                    policyWaiting=true;
                    try { startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)); }
                    catch (RuntimeException e) { policyWaiting=false; toast("W ustawieniach telefonu wyszukaj dostęp do trybu Nie przeszkadzać."); }
                }).show();
            return;
        }
        prefs().edit().putBoolean("silence",on).apply();
        Link.syncSound();
        render();
    }
    private interface SetNumber { void select(int value); }
    private void choice(String title,String[] names,int selected,SetNumber listener) {
        new AlertDialog.Builder(this).setTitle(title).setSingleChoiceItems(names,selected,(d,index)->{
            d.dismiss();listener.select(index);
        }).setNegativeButton("Anuluj",null).show();
    }
    private void number(String title,int min,int max,int value,SetNumber listener) {
        LinearLayout box=box(false);
        box.setPadding(dp(18),dp(15),dp(18),dp(4));
        LinearLayout counter=box(true);
        add(box,counter,0);
        SeekBar scale=new SeekBar(this);
        scale.setMax(max-min);
        scale.setProgress(value-min);
        scale.setThumbTintList(ColorStateList.valueOf(accent));
        scale.setProgressTintList(ColorStateList.valueOf(accent));
        scale.setContentDescription(title);
        TextView valueLabel=label(String.valueOf(value),PAPER,25,true);
        valueLabel.setGravity(Gravity.CENTER);
        TextView less=step("−","Zmniejsz o jeden",()->scale.setProgress(scale.getProgress()-1));
        TextView more=step("+","Zwiększ o jeden",()->scale.setProgress(scale.getProgress()+1));
        add(counter,less,dp(54),dp(48),0,0);
        add(counter,valueLabel,0,-2,0,1);
        add(counter,more,dp(54),dp(48),0,0);
        add(box,scale,-1,dp(48),4,0);
        scale.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s,int i,boolean user) {
                valueLabel.setText(String.valueOf(min+i));
            }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { }
        });
        LinearLayout ends=box(true);
        ends.setPadding(dp(13),0,dp(13),0);
        add(ends,label(String.valueOf(min),MUTED,13,false),0,-2,0,1);
        add(ends,label(String.valueOf(max),MUTED,13,false),-2,-2,0,0);
        add(box,ends,0);
        new AlertDialog.Builder(this).setTitle(title).setView(box).setNegativeButton("Anuluj",null)
            .setPositiveButton("Zapisz",(d,k)->listener.select(min+scale.getProgress())).show();
    }
    private TextView step(String symbol,String description,Runnable click) {
        TextView b=label(symbol,accent,24,true);
        b.setGravity(Gravity.CENTER); b.setContentDescription(description);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),shape(SURFACE,14),null));
        b.setFocusable(true);
        b.setOnClickListener(v->click.run());
        return b;
    }
    private void web(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url))); }
        catch(RuntimeException e) { toast("Nie udało się otworzyć przeglądarki."); }
    }
    private void storeRule(int mode,BluetoothDevice device) {
        if(Link.fromPower()) {toast("Najpierw zakończ sesję automatyczną.");return;}
        SharedPreferences.Editor change=prefs().edit().putInt("rule",mode);
        if(device!=null) {
            if(!Radio.allowed(this)) {toast("Brak dostępu do Bluetooth.");return;}
            change.putString("radio.address",device.getAddress()).putString("radio.name",Radio.name(device));
        } else change.remove("radio.address").remove("radio.name");
        change.apply();
        PowerWatch.reload(this);
        render();
    }
    private void pickRadio(int mode) {
        selecting=mode;
        if(!Radio.allowed(this)) {
            requestPermissions(new String[]{Radio.PERMISSION},BT_REQUEST);
            return;
        }
        java.util.List<BluetoothDevice> devices=Radio.paired(this);
        if(devices.isEmpty()) {
            new AlertDialog.Builder(this).setTitle("Wybierz radio")
                .setMessage("Włącz Bluetooth i sparuj radio w ustawieniach telefonu. Wróć tutaj, aby wybrać je z listy.")
                .setNegativeButton("Anuluj",null).setPositiveButton("Bluetooth",(d,k)->{
                    try { pickNext=true;startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)); }
                    catch(RuntimeException e) {pickNext=false;toast("Otwórz ustawienia Bluetooth telefonu.");}
                }).show();
            return;
        }
        String[] names=new String[devices.size()];
        int current=-1;
        for(int i=0;i<devices.size();i++) {
            BluetoothDevice device=devices.get(i);
            String address=device.getAddress();
            names[i]=Radio.name(device)+Radio.suffix(address);
            if(address.equals(PowerWatch.device(this))) current=i;
        }
        choice("Sparowane urządzenia",names,current,i->storeRule(mode,devices.get(i)));
    }
    private void requestStop(boolean on) {
        if(!on) {
            prefs().edit().putBoolean("force.stop",false).apply();
            forceRequested=false;
            StopBridge.cancel();render();return;
        }
        render();
        if(!StopBridge.available()) {toast("Najpierw uruchom Shevery lub Shizuku.");return;}
        new AlertDialog.Builder(this).setTitle("Wymuszać zatrzymanie?")
            .setMessage("Po utracie warunku startu i upływie ustawionego czasu Panel Y zatrzyma Yanosika, także jego nawigację i ostrzeżenia. Opcja dotyczy tylko jazdy uruchomionej automatycznie.")
            .setNegativeButton("Anuluj",null).setPositiveButton("Włącz",(d,k)->{
                if(StopBridge.permitted()) {
                    prefs().edit().putBoolean("force.stop",true).apply();render();
                } else {
                    try { forceRequested=true;Shizuku.requestPermission(StopBridge.REQUEST); }
                    catch(RuntimeException e) {forceRequested=false;toast("Sprawdź dostęp w Shevery lub Shizuku.");}
                }
            }).show();
    }
    private String clockLabel(boolean day) {
        int time=ScreenPolicy.time(this,day);
        return String.format(java.util.Locale.ROOT,"%02d:%02d",time/60,time%60);
    }
    private void display(LinearLayout root) {
        LinearLayout c=card(root,SURFACE,17);
        text(c,"Na czas działania widoku AA",PAPER,17,true,2);
        text(c,"Zmiany dotyczą całego telefonu. Po rozłączeniu Panel Y przywróci poprzednie ustawienia.",MUTED,14,false,6);
        screenHint=text(c,"",accent,14,true,10);
        writeGrant=button(c,"Zezwól na zmianę ustawień",false,10,this::writePermission);
        line(c);
        text(c,"Automatyczny obrót",PAPER,16,true,15);
        button(c,ScreenPolicy.ROTATION[ScreenPolicy.rotate(this)],false,10,
                ()->choice("Automatyczny obrót",ScreenPolicy.ROTATION,ScreenPolicy.rotate(this),i->configure("rotation",i)));
        text(c,"Jasność",PAPER,16,true,17);
        button(c,ScreenPolicy.LIGHT[ScreenPolicy.light(this)],false,10,
                ()->choice("Jasność ekranu",ScreenPolicy.LIGHT,ScreenPolicy.light(this),i->{
                    if(i==1 && !getPackageManager().hasSystemFeature(PackageManager.FEATURE_SENSOR_LIGHT)) {
                        toast("Brak czujnika światła. Możesz wybrać harmonogram.");
                        return;
                    }
                    configure("light",i);
                }));
        if(ScreenPolicy.light(this)==1) text(c,"Jasność dobiera Android na podstawie czujnika światła.",MUTED,14,false,9);
        if(ScreenPolicy.light(this)==2) {
            LinearLayout time=card(root,SURFACE,13);
            text(time,"Harmonogram",PAPER,17,true,0);
            text(time,"Dotknij godziny lub procentu, żeby zmienić wartość.",MUTED,14,false,6);
            periodRow(time,true);
            periodRow(time,false);
        }
    }
    private void periodRow(LinearLayout parent,boolean day) {
        String name=day?"Dzień":"Noc";
        LinearLayout row=box(true);
        add(parent,row,11);
        add(row,label(name,PAPER,15,true),0,-2,0,1);
        LinearLayout start=box(false), brightness=box(false);
        add(row,start,0,-2,0,1.3f); add(row,new View(this),dp(7),1,0,0); add(row,brightness,0,-2,0,1.1f);
        TextView time=button(start,clockLabel(day),false,0,()->{
            int from=ScreenPolicy.time(this,day);
            new TimePickerDialog(this,(v,h,m)->{
                if(h*60+m==ScreenPolicy.time(this,!day)) {toast("Wybierz dwie różne godziny.");return;}
                configure(day?"day.begin":"night.begin",h*60+m);
            },from/60,from%60,true).show();
        });
        time.setContentDescription(name+" od "+clockLabel(day));
        TextView light=button(brightness,ScreenPolicy.percent(this,day)+"%",false,0,
                ()->number(name+" · jasność (%)",5,100,ScreenPolicy.percent(this,day),
                    value->configure(day?"day.light":"night.light",value)));
        light.setContentDescription(name+" · jasność "+ScreenPolicy.percent(this,day)+"%");
    }
    private void configure(String key,int v) {
        prefs().edit().putInt(key,v).apply();
        ScreenPolicy.applyChanges(this);retheme();
        if(ScreenPolicy.configured(this) && !ScreenPolicy.allowed(this)) {
            new AlertDialog.Builder(this).setTitle("Zezwolić na zmianę ustawień?")
                .setMessage("Aby zmieniać obrót lub jasność razem z usługą, włącz dla Panelu Y zgodę na modyfikację ustawień systemowych.")
                .setPositiveButton("Ustawienia",(d,k)->writePermission()).setNegativeButton("Później",null).show();
        }
    }
    private void writePermission() {
        try {
            screenWaiting=true;
            startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,Uri.parse("package:"+getPackageName())));
        } catch(RuntimeException e) { screenWaiting=false; toast("Wyszukaj w telefonie „Modyfikacja ustawień systemowych”."); }
    }
    private void releases(LinearLayout root) {
        LinearLayout c=card(root,SURFACE,17);
        text(c,"Panel Y  ·  "+Updates.installed(this),PAPER,17,true,1);
        text(c,"Kanał wydań",MUTED,14,false,15);
        String[] channels={"Stabilne","Stabilne i beta"};
        int selected=Updates.beta(this)?1:0;
        button(c,channels[selected],false,7,()->choice("Kanał wydań",channels,selected,i->{
            prefs().edit().putBoolean("includeBeta",i==1).apply();retheme();
        }));
        toggle(c,"Sprawdzaj przy otwarciu",Updates.automatic(this),9,
                (v,on)->prefs().edit().putBoolean("autoUpdates",on).apply());
        text(c,"Najwyżej raz dziennie przy otwarciu panelu. Sprawdzenie pobiera listę wydań z GitHuba. Sam decydujesz o pobraniu APK.",MUTED,14,false,1);
        line(c);
        updateMessage=text(c,"",accent,15,true,14);
        checkButton=button(c,"Sprawdź teraz",true,14,()->Updates.check(this,true));
        releaseButton=button(c,"Otwórz GitHub",false,9,()->web(Updates.url(this)));
    }
    private void changePower(boolean enable) {
        if (!enable) {
            PowerWatch.disable(this);
            render();
            return;
        }
        updating=true; charge.setChecked(false); updating=false;
        Target t=new Target(this);
        if (t.error!=null) { toast(t.error); return; }
        if(!validRule()) return;
        new AlertDialog.Builder(this).setTitle("Włączyć automatykę?")
            .setMessage("Warunek startu  ·  "+PowerWatch.description(this)+".\n\nPanel Y otworzy Yanosika na odblokowanym telefonie. Zmiana widoku może przerwać trasę. Po utracie połączenia rozłączy widok AA po "+PowerWatch.delay(this)+" s. W tle będzie działać usługa z powiadomieniem.")
            .setNegativeButton("Anuluj",null)
            .setPositiveButton("Włącz",(d,k)->{
                if (!PowerWatch.permitted(this)) overlay(false,true);
                else enablePower();
            }).setOnCancelListener(d->render()).show();
    }
    private boolean validRule() {
        int mode=PowerWatch.mode(this);
        if(mode==0) return true;
        if(!Radio.allowed(this) || PowerWatch.device(this).isEmpty()) {
            toast("Wybierz urządzenie Bluetooth, a potem włącz automatykę.");
            pickRadio(mode);
            return false;
        }
        return true;
    }
    private void enablePower() {
        if(!validRule()) return;
        Target t=new Target(this);
        if (t.error!=null) { toast(t.error); render(); return; }
        if (!PowerWatch.enable(this,t.version)) toast("Android nie pozwolił włączyć automatyki.");
        else if (needsNotifications()) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},42);
        render();
    }
    private boolean needsNotifications() {
        return Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                !=PackageManager.PERMISSION_GRANTED;
    }
    private void overlay(boolean drive,boolean power) {
        new AlertDialog.Builder(this).setTitle("Automatyczny powrót do Yanosika")
            .setMessage("Gdy po odliczaniu pojawia się pulpit, Android może wymagać zgody „Wyświetlanie nad innymi aplikacjami”. W ustawieniach wybierz Panel Y i włącz zgodę. Panel nie rysuje nakładek. Bez zgody może być potrzebne dotknięcie powiadomienia.")
            .setPositiveButton("Otwórz ustawienia",(d,k)->{
                manualAfterGrant=drive; chargerAfterGrant=power;
                try {
                    startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));
                } catch (RuntimeException e) {
                    manualAfterGrant=false; chargerAfterGrant=false;
                    toast("W ustawieniach Androida wyszukaj „Wyświetlanie nad innymi aplikacjami”.");
                }
            })
            .setNegativeButton(drive?"Uruchom bez zgody":"Anuluj",(d,k)->{
                if (drive) { prefs().edit().putBoolean("askedOverlay",true).apply(); toggleDrive(); }
            }).show();
    }
    private void operation(Intent i) {
        if (!(this instanceof SwitchPanel)) return;
        String action=i.getAction();
        auto=SwitchPanel.TILE.equals(action);
        powerNext=SwitchPanel.POWER.equals(action);
        rescueNext=Link.RESUME.equals(action);
    }
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        if(settings()) section=DriveRules.limit(getIntent().getIntExtra("section",0),0,PAGES.length-1);
        if(section==AUTOMATION) {
            Shizuku.addRequestPermissionResultListener(bridgeResult);
            Shizuku.addBinderReceivedListener(binderReady);
            Shizuku.addBinderDeadListener(binderLost);
        }
        if (b==null && getClass()==Panel.class && launchFromIcon(getIntent())){
            if(ObdService.option(this,"panelAuto"))ObdService.start(this,true);
            else if(ObdService.option(this,"serviceAuto"))ObdService.start(this,false);
        }
        if (b==null) operation(getIntent());
        aboutNext=b==null ? launchFromIcon(getIntent()) && showOnStart() : b.getBoolean("about");
        if (b!=null) {
            wanted=b.getInt("wanted",NONE);
            asked=b.getBoolean("asked");
            policyWaiting=b.getBoolean("policyWaiting");
            manualAfterGrant=b.getBoolean("driveGrant");
            chargerAfterGrant=b.getBoolean("powerGrant");
            screenWaiting=b.getBoolean("write");
            selecting=b.getInt("selecting",-1);
            pickNext=b.getBoolean("pick");
            forceRequested=b.getBoolean("forceRequested");
        }
        makeUi();
    }
    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        operation(i);
        if (launchFromIcon(i) && showOnStart()) aboutNext=true;
    }
    @Override protected void onSaveInstanceState(Bundle b) {
        b.putInt("wanted",wanted);
        b.putBoolean("asked",asked);
        b.putBoolean("policyWaiting",policyWaiting);
        b.putBoolean("driveGrant",manualAfterGrant);
        b.putBoolean("powerGrant",chargerAfterGrant);
        b.putBoolean("write",screenWaiting);
        b.putInt("selecting",selecting);
        b.putBoolean("pick",pickNext);
        b.putBoolean("forceRequested",forceRequested);
        b.putBoolean("about",about!=null && about.isShowing());
        super.onSaveInstanceState(b);
    }
    @Override protected void onResume() {
        super.onResume();
        resumed=true;
        ObdService.visibility(this,true);
        Link.ui.post(obdUpdate);
        target=new Target(this);
        if (Palette.accent(this)!=accent || rats!=ratsOn()) makeUi();
        if(Link.state==Link.OFF) ScreenPolicy.recover(this);
        if(screenWaiting) {
            screenWaiting=false;
            if(ScreenPolicy.allowed(this)) ScreenPolicy.applyChanges(this);
            else toast("Bez zgody Panel nie zmieni ustawień ekranu.");
        }
        if(pickNext && selecting>0) {
            pickNext=false;pickRadio(selecting);
        }
        Link.watchers.add(observer);
        if (Link.state==Link.OFF && !Quiet.end(this)) error="Sprawdź regułę Panel Y w trybie Nie przeszkadzać.";
        if (policyWaiting) {
            policyWaiting=false;
            if (Quiet.allowed(this)) changeSound(true);
            else toast("Brak dostępu. Wyciszenie pozostało wyłączone.");
        }
        if (Quiet.enabled(this) && !Quiet.allowed(this)) {
            prefs().edit().putBoolean("silence",false).apply();
            toast("Brak dostępu do trybu Nie przeszkadzać. Wyciszenie wyłączone.");
        }
        if (settings()) {
            if (chargerAfterGrant) {
                chargerAfterGrant=false;
                if (PowerWatch.permitted(this)) enablePower();
                else toast("Brak zgody. Automatyka jest wyłączona.");
            }
            render(); refreshWallpaper();
            return;
        }
        if (PowerWatch.enabled(this) && !PowerWatch.running()) PowerWatch.restore(this);
        if (rescueNext) {
            rescueNext=false;
            if (!Link.pending()) { finish(); return; }
        }
        if (powerNext) {
            powerNext=false;
            if (!PowerWatch.canStart(this) || !PowerWatch.approved(this,target) || Link.state!=Link.OFF) {
                finish(); return;
            }
            PowerWatch.claimed();
            wanted=Link.ON;
            Link.begin(this,true);
        }
        if (Link.pending()) { wanted=Link.ON; auto=false; }
        if (aboutNext && wanted==NONE && Link.state==Link.OFF) showAbout();
        if(launchFromIcon(getIntent()) && wanted==NONE) Updates.check(this,false);
        aboutNext=false;
        render();
        refreshWallpaper();
        if (manualAfterGrant) {
            manualAfterGrant=false;
            prefs().edit().putBoolean("askedOverlay",true).apply();
            if (Link.state==Link.OFF && accepted()) toggleDrive();
        } else if (auto) {
            auto=false;
            if (Link.state==Link.ON || (accepted() && target.error==null && Link.state==Link.OFF)) toggleDrive();
        }
    }
    @Override protected void onPause() {
        ObdService.visibility(this,false); Link.ui.removeCallbacks(obdUpdate);
        resumed=false; wallRequest++; Link.ui.removeCallbacks(deliver); Link.watchers.remove(observer);
        super.onPause();
    }
    @Override protected void onDestroy() {
        if(section==AUTOMATION) {
            Shizuku.removeRequestPermissionResultListener(bridgeResult);
            Shizuku.removeBinderReceivedListener(binderReady);
            Shizuku.removeBinderDeadListener(binderLost);
        }
        if (about!=null) about.dismiss();
        super.onDestroy();
    }
    private void render() {
        if (!resumed || target==null) return;
        boolean on=Link.state==Link.ON, busy=!on && Link.state!=Link.OFF;
        if (wanted==Link.ON && (Link.state==Link.OFF || (on && !Link.pending()))) wanted=NONE;
        if (Link.problem!=null && !on) wanted=NONE;
        String why=target.error!=null? target.error : error!=null? error : Link.problem;
        boolean ok=target.error==null;
        int sec=Link.seconds(this);
        if (settings()) { renderOptions(sec,busy); return; }
        if (Link.pending() && wanted==NONE) wanted=Link.ON;
        status.setText(busy?"PRZEŁĄCZANIE":on?"USŁUGA POŁĄCZONA":ok?"YANOSIK":"WYMAGANA KONFIGURACJA");
        title.setText(busy ? (Link.state==Link.CLOSING?"Rozłączanie…":Link.state==Link.WARM?"Start Yanosika…":"Łączenie…")
                :on?"Widok AA na telefonie":ok?"Zwykły widok":"Sprawdź Yanosika");
        detail.setTextColor(why!=null ? WARN : MUTED);
        detail.setText(why!=null ? why : busy ? (Link.state==Link.CLOSING?"Przywracam zwykły widok.":"Zaczekaj na otwarcie widoku zgłoszeń.")
                :on?"Sprawdź GPS i ostrzeżenia w Yanosiku. Rozłączenie może zakończyć trasę."
                : !accepted() ? "Najpierw skonfiguruj Yanosika. Testuj na postoju bez podłączonego Android Auto. Zmiana widoku może przerwać trasę i ostrzeżenia."
                : sec>0 ? "Panel otworzy Yanosika, a po "+sec+" s połączy się z usługą widoku AA." : "Otwórz Yanosika przed włączeniem widoku AA.");
        action.setText(on?"Wróć do zwykłego widoku":busy?"Przełączanie…":!ok?"Sprawdź ponownie":
                accepted()?"Włącz widok AA":"Rozumiem, włącz widok AA");
        open.setText(busy?"Anuluj łączenie":target.launch==null?"Yanosik w Google Play":"Otwórz Yanosika");
        action.setEnabled(!busy && wanted==NONE); action.setAlpha(action.isEnabled()?1f:.58f);
        open.setEnabled(Link.state!=Link.CLOSING && wanted!=Link.OFF);
        boolean permit=PowerWatch.permitted(this);
        permissionButton.setVisibility(permit?View.GONE:View.VISIBLE);
        String autoLabel=!PowerWatch.enabled(this)?"wyłączona":!PowerWatch.running()?"uruchamianie…":
                !permit || (PowerWatch.mode(this)!=0 && !Radio.allowed(this))?"brak zgody":PowerWatch.description(this);
        summary.setText("Start  ·  "+sec+" s      Wyciszenie  ·  "+(Quiet.enabled(this)?"tak":"nie")+
                "\nAutomatyka  ·  "+autoLabel+
                (ScreenPolicy.pending(this) && !ScreenPolicy.allowed(this)?"\nEkran  ·  przywróć zgodę w ustawieniach":""));
        updateBanner.setVisibility(Updates.newer(this)?View.VISIBLE:View.GONE);
        updateBanner.setText("Dostępna aktualizacja Panelu Y");
        Link.ui.removeCallbacks(deliver);
        if ((wanted==Link.ON && (Link.state==Link.READY || Link.readyToOpen())) ||
                (wanted==Link.OFF && Link.state==Link.OFF))
            Link.ui.postDelayed(deliver,Link.state==Link.READY?60:230);
    }
    private void renderOptions(int sec,boolean busy) {
        if(section==0) {
            autoSummary.setText(PowerWatch.enabled(this)?PowerWatch.description(this)+"  ·  "+PowerWatch.status(this):
                    "Ładowarka, Bluetooth i rozłączanie");
            screenSummary.setText(!ScreenPolicy.allowed(this) && (ScreenPolicy.pending(this) || ScreenPolicy.configured(this))?
                "Ekran wymaga zgody Androida":"Autoobrót i jasność w trybie AA");
            releaseSummary.setText(Updates.newer(this)?"Nowe wydanie na GitHubie":"GitHub  ·  "+(Updates.beta(this)?"stabilne i beta":"stabilne"));
        } else if(section==AUTOMATION) {
            boolean enabled=PowerWatch.enabled(this),permit=PowerWatch.permitted(this);
            updating=true;
            charge.setChecked(enabled);force.setChecked(StopBridge.enabled(this));
            updating=false;
            chargeHint.setText(enabled && !PowerWatch.approved(this,target)?
                    "Potwierdź wersję Yanosika, włączając widok AA ręcznie.":PowerWatch.status(this));
            ruleButton.setText(PowerWatch.description(this));
            boolean locked=Link.fromPower();
            ruleButton.setEnabled(!locked);ruleButton.setAlpha(locked?.6f:1f);
            radioButton.setVisibility(PowerWatch.mode(this)!=0?View.VISIBLE:View.GONE);
            radioButton.setText(Radio.allowed(this)?prefs().getString("radio.name","Wybierz radio")+
                    Radio.suffix(PowerWatch.device(this)):"Zezwól na Bluetooth");
            radioButton.setEnabled(!locked);radioButton.setAlpha(locked?.6f:1f);
            graceButton.setText(PowerWatch.delay(this)==0?"Rozłącz od razu":"Rozłącz po "+PowerWatch.delay(this)+" s");
            graceButton.setEnabled(!locked);graceButton.setAlpha(locked?.6f:1f);
            if(returnHint!=null) {
                returnHint.setText(permit?"Zgoda na otwarcie Yanosika z tła jest aktywna.":
                        "Aby Yanosik wrócił na ekran po odliczaniu, zezwól na wyświetlanie nad innymi aplikacjami.");
                grant.setVisibility(permit?View.GONE:View.VISIBLE);
            }
            forceHint.setText(!StopBridge.available()?"Usługa Shevery lub Shizuku jest niedostępna.":
                    StopBridge.permitted()?"Dostęp przyznany.":"Usługa działa. Brak zgody dla Panelu Y.");
        } else if(section==SCREEN) {
            boolean ok=ScreenPolicy.allowed(this);
            boolean needs=ScreenPolicy.configured(this) || ScreenPolicy.pending(this);
            screenHint.setText(!ok && ScreenPolicy.pending(this)?"Przywróć zgodę, aby odzyskać poprzednie ustawienia.":
                !needs?"Używam ustawień telefonu.":!ok?"Brakuje zgody Androida.":Link.state==Link.ON && !Link.pending()?
                "Usługa AA jest połączona.":"Zmiany zostaną zastosowane po starcie usługi.");
            writeGrant.setVisibility(ok || !needs?View.GONE:View.VISIBLE);
        } else if(section==RELEASES) {
            updateMessage.setText(Updates.message(this));
            checkButton.setEnabled(!Updates.checking(this));
            releaseButton.setText(Updates.newer(this)?"Otwórz nowe wydanie":"Wszystkie wydania na GitHubie");
        } else if(section==DRIVE) renderDrive(sec,busy);
        else if(section==LOOK) renderLook();
    }
    private void renderDrive(int sec,boolean busy) {
        delayLabel.setText(sec+" s");
        delay.setEnabled(!busy);
        updating=true;
        silence.setChecked(Quiet.enabled(this));
        updating=false;
        audioHint.setTextColor(Quiet.enabled(this)?WARN:MUTED);
        audioHint.setText(Quiet.enabled(this)?
                "Nie przeszkadzać może wyciszyć też alarmy i ostrzeżenia Yanosika. Po rozłączeniu Panel usunie swoją regułę.":
                "Włącz tryb Nie przeszkadzać razem z widokiem AA. Wyciszy też multimedia, alarmy i ostrzeżenia Yanosika.");
    }
    private void renderLook() {
        updating=true;popup.setChecked(showOnStart());dynamic.setChecked(Palette.dynamic(this));updating=false;
        dynamicHint.setText((Build.VERSION.SDK_INT>=31?"Akcent z palety Androida.":"Akcent z kolorów tapety.")+
                (Palette.dynamic(this)?" Wybór motywu wyłączy kolory dynamiczne.":""));
        diagnostic.setText("Panel Y 3.0 α1   /   Android "+Build.VERSION.RELEASE+
                (target.version==null?"":"\nYanosik "+target.version)+(target.service==null?"":"\n"+target.service));
    }
    private void toggleDrive() {
        if (wanted!=NONE) return;
        error=null;
        if (Link.state==Link.ON) {
            wanted=Link.OFF;
            Link.end(); return;
        }
        if (Link.state!=Link.OFF) return;
        target=new Target(this);
        if (target.error!=null) { render(); return; }
        if (!accepted()) {
            prefs().edit().putString("accepted",target.version).apply();
            if (Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                    !=PackageManager.PERMISSION_GRANTED) {
                asked=true;
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},41);
                return;
            }
        }
        if (!PowerWatch.permitted(this) && !prefs().getBoolean("askedOverlay",false)) {
            overlay(true,false); return;
        }
        wanted=Link.ON;
        Link.begin(this,false);
    }
    @Override public void onRequestPermissionsResult(int code,String[] p,int[] result) {
        super.onRequestPermissionsResult(code,p,result);
        if (code==41 && asked) {
            asked=false;
            if (Link.state==Link.OFF) {
                if (resumed) toggleDrive(); else auto=true;
            }
        }
        if (code==BT_REQUEST && selecting>0) {
            if(Radio.allowed(this)) {
                if(resumed) pickRadio(selecting);else pickNext=true;
            } else toast("Brak dostępu do Bluetooth. Pozostałe ustawienia bez zmian.");
        }
        if (code==42 && needsNotifications()) toast("Bez powiadomień nie zobaczysz przycisku awaryjnego startu.");
    }
    private void openY(boolean finalStart) {
        try {
            target=new Target(this);
            if (target.launch==null) {
                if (finalStart) { Link.failLaunch(); return; }
                startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://play.google.com/store/apps/details?id="+Target.PKG)));
                return;
            }
            startActivity(new Intent(target.launch).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            if (finalStart) Link.delivered();
            finish();
        } catch (RuntimeException e) {
            if (finalStart) Link.failLaunch();
            error="Nie udało się otworzyć aplikacji. Uruchom ją z ekranu głównego.";
            render(); toast(error);
        }
    }
}
