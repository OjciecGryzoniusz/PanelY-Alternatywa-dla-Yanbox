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

public class Panel extends Activity {
    private static final int PAPER=0xfff6f7fa, MUTED=0xffb7bec9, BASE=0xff0f1217,
        INK=0xff11151b, SURFACE=0xff1d222b, WARN=0xffffbd91;
    private static final int NONE=-1;
    private int accent, wanted=NONE, wallRequest;
    private boolean resumed, auto, asked, policyWaiting, aboutNext, updating;
    private Target target;
    private ScrollView scroll;
    private TextView status,title,detail,action,open,diagnostic,delayLabel,dynamicHint,audioHint;
    private Switch silence, popup, dynamic;
    private SeekBar delay;
    private AlertDialog about;
    private String error;
    private final Runnable observer=this::render;
    private final Runnable deliver=()->{
        if (!resumed || isFinishing() || (about!=null && about.isShowing())) return;
        if (wanted==Link.ON && Link.state==Link.READY) {
            Link.firstLaunch(this,new Target(this));
        } else if (wanted==Link.ON && Link.pending()) {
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
        return !(this instanceof SwitchPanel) && (Intent.ACTION_MAIN.equals(i.getAction()) || i.getAction()==null);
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
        LinearLayout c=box(false); c.setBackground(shape(bg,21)); c.setPadding(dp(16),dp(15),dp(16),dp(16));
        add(parent,c,top); return c;
    }
    private void line(LinearLayout parent) {
        View divider=new View(this); divider.setBackgroundColor(0x22ffffff);
        add(parent,divider,-1,dp(1),15,0);
    }
    private void heading(LinearLayout parent) {
        LinearLayout row=box(true);
        ImageView mark=new ImageView(this);
        mark.setImageResource(R.drawable.ic_gauge); mark.setColorFilter(INK);
        mark.setBackground(shape(accent,24)); mark.setPadding(dp(7),dp(7),dp(7),dp(7));
        add(row,mark,dp(39),dp(39),0,0);
        TextView name=label("Panel Y",PAPER,25,true);
        name.setPadding(dp(11),0,0,0);
        add(row,name,0,-2,0,1);
        TextView ver=label("2.0",accent,14,true);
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
        scroll.setFillViewport(true); scroll.setBackgroundColor(BASE);
        scroll.setOnApplyWindowInsetsListener((v,insets)->{
            v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
        LinearLayout root=box(false);
        int space=Math.max(dp(17),(getResources().getDisplayMetrics().widthPixels-dp(520))/2);
        root.setPadding(space,dp(20),space,dp(25));
        scroll.addView(root,new ScrollView.LayoutParams(-1,-2));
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
        text(root,"Podczas jazdy",PAPER,19,true,21);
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
        text(root,"Wygląd",PAPER,19,true,21);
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
        popup=toggle(colors,"Pokaż opis przy starcie",showOnStart(),8,
                (v,on)->prefs().edit().putBoolean("showAbout",on).apply());
        button(colors,"O projekcie i wsparciu",false,5,this::showAbout);
        text(root,"Szybkie ustawienia",PAPER,19,true,22);
        text(root,"Rozwiń panel dwa razy, dotknij ołówka i dodaj kafelek „Yanosik AA”. Dotknij go ponownie, aby wrócić do zwykłego widoku.",MUTED,14,false,8);
        if (Build.VERSION.SDK_INT>=33) button(root,"Dodaj kafelek",false,11,this::requestTile);
        diagnostic=text(root,"",0xff9fa9b7,12,false,19);
        diagnostic.setTextIsSelectable(true);
        setContentView(scroll);
        if (position>0) scroll.post(()->scroll.scrollTo(0,position));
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
                if (shade==null) dynamicHint.setText("Brak palety tapety. Używam zapisanego motywu.");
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
            updating=true; popup.setChecked(!hide); updating=false;
        });
        button(body,"Przejdź do panelu",true,9,()->about.dismiss());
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
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        auto=this instanceof SwitchPanel && b==null;
        aboutNext=b==null ? launchFromIcon(getIntent()) && showOnStart() : b.getBoolean("about");
        if (b!=null) {
            wanted=b.getInt("wanted",NONE);
            asked=b.getBoolean("asked");
            policyWaiting=b.getBoolean("policyWaiting");
        }
        makeUi();
    }
    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        if (this instanceof SwitchPanel && wanted==NONE) auto=true;
        if (launchFromIcon(i) && showOnStart()) aboutNext=true;
    }
    @Override protected void onSaveInstanceState(Bundle b) {
        b.putInt("wanted",wanted);
        b.putBoolean("asked",asked);
        b.putBoolean("policyWaiting",policyWaiting);
        b.putBoolean("about",about!=null && about.isShowing());
        super.onSaveInstanceState(b);
    }
    @Override protected void onResume() {
        super.onResume();
        resumed=true;
        target=new Target(this);
        if (Palette.accent(this)!=accent) makeUi();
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
        if (Link.pending() && Link.RESUME.equals(getIntent().getAction())) wanted=Link.ON;
        if (aboutNext && wanted==NONE && !Link.pending()) showAbout();
        aboutNext=false;
        render();
        refreshWallpaper();
        if (auto) {
            auto=false;
            if (Link.state==Link.ON || (accepted() && target.error==null && Link.state==Link.OFF)) toggleDrive();
        }
    }
    @Override protected void onPause() {
        resumed=false; wallRequest++; Link.ui.removeCallbacks(deliver); Link.watchers.remove(observer);
        super.onPause();
    }
    @Override protected void onDestroy() {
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
        delayLabel.setText(sec+" s");
        delay.setEnabled(!busy);
        updating=true;
        silence.setChecked(Quiet.enabled(this)); popup.setChecked(showOnStart()); dynamic.setChecked(Palette.dynamic(this));
        updating=false;
        audioHint.setTextColor(Quiet.enabled(this)?WARN:MUTED);
        audioHint.setText(Quiet.enabled(this)?
                "Nie przeszkadzać może wyciszyć też alarmy i ostrzeżenia Yanosika. Po rozłączeniu Panel usunie swoją regułę.":
                "Włącz tryb Nie przeszkadzać razem z widokiem AA. Wyciszy też multimedia, alarmy i ostrzeżenia Yanosika.");
        dynamicHint.setText((Build.VERSION.SDK_INT>=31?"Akcent z palety Androida.":"Akcent z kolorów tapety.")+
                (Palette.dynamic(this)?" Wybór motywu wyłączy automatykę.":""));
        diagnostic.setText("Panel Y 2.0   /   Android "+Build.VERSION.RELEASE+
                (target.version==null?"":"\nYanosik "+target.version)+(target.service==null?"":"\n"+target.service));
        Link.ui.removeCallbacks(deliver);
        if ((wanted==Link.ON && (Link.state==Link.READY || Link.pending())) ||
                (wanted==Link.OFF && Link.state==Link.OFF))
            Link.ui.postDelayed(deliver,Link.state==Link.READY?60:230);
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
        wanted=Link.ON;
        Link.begin(this);
    }
    @Override public void onRequestPermissionsResult(int code,String[] p,int[] result) {
        super.onRequestPermissionsResult(code,p,result);
        if (code==41 && asked) { asked=false; auto=true; if(resumed){auto=false;toggleDrive();} }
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
