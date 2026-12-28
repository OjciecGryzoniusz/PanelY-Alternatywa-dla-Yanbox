package pl.calisil.panel;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;

public class Panel extends Activity {
    private static final int GOLD=0xffffcc43, WHITE=0xfff5f7fa, MUTED=0xffbac3cf, BG=0xff101317, SURFACE=0xff20252c;
    private static final int NONE=-1;
    private int wanted=NONE;
    private boolean resumed, auto, asked;
    private Target target;
    private TextView status, info, details, action, open, intro, instruction, diagnostic, note;
    private String localError;
    private final Runnable observer=this::render;
    private final Runnable deliver=() -> {
        if (resumed && wanted==Link.state && wanted!=NONE) {
            wanted=NONE;
            openY();
        }
    };
    private int dp(int d) { return Math.round(d * getResources().getDisplayMetrics().density); }
    private LinearLayout column() {
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }
    private GradientDrawable box(int color,int r) {
        GradientDrawable g=new GradientDrawable();
        g.setColor(color); g.setCornerRadius(dp(r));
        return g;
    }
    private void add(LinearLayout l, View v, int width, int height, int margin) {
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(width,height);
        lp.topMargin=dp(margin); l.addView(v,lp);
    }
    private TextView text(LinearLayout l,String str,int color,int size,boolean bold,int margin) {
        TextView t=new TextView(this);
        t.setText(str); t.setTextColor(color); t.setTextSize(size); t.setIncludeFontPadding(false);
        t.setLineSpacing(dp(2),1f);
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        add(l,t,-1,-2,margin);
        return t;
    }
    private TextView button(LinearLayout l,String str,int bg,int fg, Runnable call) {
        Button b=new Button(this);
        b.setAllCaps(false); b.setText(str); b.setTextSize(16); b.setTextColor(fg);
        b.setPadding(dp(12),dp(12),dp(12),dp(12)); b.setMinHeight(dp(52)); b.setGravity(Gravity.CENTER);
        b.setStateListAnimator(null);
        b.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x42999999),box(bg,15),null));
        b.setOnClickListener(v -> call.run());
        add(l,b,-1,-2,12); return b;
    }
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        auto = this instanceof SwitchPanel && b==null;
        if (b!=null) {
            wanted=b.getInt("wanted",NONE);
            asked=b.getBoolean("asked");
        }
        ScrollView scroll=new ScrollView(this);
        scroll.setFillViewport(true); scroll.setBackgroundColor(BG);
        scroll.setOnApplyWindowInsetsListener((v,insets) -> {
            v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),
                         insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
        LinearLayout root=column();
        root.setPadding(dp(22),dp(20),dp(22),dp(26));
        scroll.addView(root,new ScrollView.LayoutParams(-1,-2));
        LinearLayout header=new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon=new ImageView(this);
        icon.setImageResource(R.drawable.ic_app);
        add(header,icon,dp(34),dp(34),0);
        TextView title=text(header,"   PANEL Y",GOLD,14,true,0);
        title.setLetterSpacing(0.13f);
        add(root,header,-1,-2,0);
        text(root,"Widok Yanosika",WHITE,29,true,18);
        LinearLayout card=column(); card.setBackground(box(SURFACE,18));
        card.setPadding(dp(17),dp(16),dp(17),dp(17));
        add(root,card,-1,-2,18);
        status=text(card,"",GOLD,14,true,0);
        info=text(card,"",WHITE,20,true,7);
        details=text(card,"",MUTED,14,false,6);
        intro=text(root,"",MUTED,15,false,16);
        note=text(root,"",0xffffca95,14,true,12);
        action=button(root,"Włącz widok AA",GOLD,BG,this::onToggle);
        open=button(root,"Otwórz Yanosika",SURFACE,WHITE,() -> {
            if (Link.state==Link.STARTING) { wanted=NONE; Link.end(); }
            else openY();
        });
        text(root,"Kafelek „Yanosik AA”",WHITE,18,true,24);
        instruction=text(root,"Rozwiń panel dwa razy. Dotknij ołówka i przeciągnij kafelek z licznikiem do aktywnych ustawień. Kliknij go ponownie, by wrócić do zwykłego widoku.",MUTED,14,false,6);
        if (Build.VERSION.SDK_INT>=33) button(root,"Dodaj kafelek",SURFACE,GOLD,this::requestTile);
        diagnostic=text(root,"",0xff9caab9,12,false,20);
        diagnostic.setTextIsSelectable(true);
        setContentView(scroll);
    }
    private void requestTile() {
        if (Build.VERSION.SDK_INT<33) return;
        try {
            getSystemService(StatusBarManager.class).requestAddTileService(
                new ComponentName(this,Quick.class),"Yanosik AA",Icon.createWithResource(this,R.drawable.ic_gauge),
                getMainExecutor(), result -> {
                  if (result==StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ||
                      result==StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED)
                    instruction.setText("Kafelek jest w szybkich ustawieniach. Dotknij go, by przełączyć widok.");
                });
        } catch (RuntimeException e) { Toast.makeText(this,"Dodaj kafelek ręcznie w szybkich ustawieniach.",Toast.LENGTH_LONG).show(); }
    }
    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        if (this instanceof SwitchPanel && wanted==NONE) auto=true;
    }
    @Override protected void onSaveInstanceState(Bundle b) {
        b.putInt("wanted",wanted); b.putBoolean("asked",asked);
        super.onSaveInstanceState(b);
    }
    @Override protected void onResume() {
        super.onResume(); resumed=true;
        target = new Target(this);
        Link.watchers.add(observer);
        render();
        if (auto) {
            auto=false;
            if (Link.state==Link.ON || (accepted() && target.error==null && Link.state==Link.OFF)) onToggle();
        }
    }
    @Override protected void onPause() {
        resumed=false; Link.ui.removeCallbacks(deliver); Link.watchers.remove(observer); super.onPause();
    }
    private SharedPreferences prefs() { return getSharedPreferences("settings",MODE_PRIVATE); }
    private boolean accepted() { return target.version!=null && target.version.equals(prefs().getString("accepted","")); }
    private void render() {
        if (!resumed) return;
        boolean on=Link.state==Link.ON, busy=Link.state==Link.STARTING||Link.state==Link.CLOSING;
        if (wanted==Link.ON && Link.state==Link.OFF) wanted=NONE;
        String trouble=localError!=null?localError:Link.problem;
        if (trouble!=null) wanted=NONE;
        String why=target.error!=null?target.error:trouble;
        boolean ok=target.error==null;
        status.setText(busy ? "PRZEŁĄCZANIE" : on ? "USŁUGA POŁĄCZONA" : ok ? "TRYB AA WYŁĄCZONY" : "BRAK ZGODNEJ USŁUGI");
        status.setTextColor(on?0xff75e3b2:GOLD);
        info.setText(busy ? (Link.state==Link.STARTING ? "Łączenie z Yanosikiem…" : "Powrót do aplikacji…")
                 : on ? "Widok AA na telefonie" : ok ? "Zwykły widok" : "Sprawdź Yanosika");
        details.setText(why!=null ? why : Link.state==Link.STARTING ? "Czekam na usługę Yanosika. Pierwsze uruchomienie może potrwać do 45 s."
                : Link.state==Link.CLOSING ? "Zwalniam połączenie z usługą." : on ? "Sprawdź widok i działanie ostrzeżeń w Yanosiku."
                : "Kafelek przełącza usługę Yanosika bez projekcji obrazu na radio.");
        details.setTextColor(why==null?MUTED:0xffffbb97);
        intro.setText(on ? "Połączenie działa do rozłączenia lub zatrzymania usługi przez system. Kafelek pokazuje stan połączenia, nie potwierdza działania GPS."
          : "Najpierw otwórz i skonfiguruj Yanosika. Przyznaj mu dostęp do lokalizacji. Testuj na postoju, bez podłączonego radia.");
        note.setText("Zmiana widoku może zamknąć okno Yanosika i przerwać trasę lub ostrzeżenia.");
        action.setText(on ? "Wróć do zwykłego widoku" : busy ? "Chwileczkę…" : !ok ? "Sprawdź ponownie"
               : accepted() ? "Włącz widok AA" : "Rozumiem, włącz widok AA");
        open.setText(Link.state==Link.STARTING ? "Anuluj łączenie" : target.launch==null ? "Yanosik w Google Play" : "Otwórz Yanosika");
        boolean pending=busy || wanted!=NONE;
        action.setEnabled(!pending); action.setAlpha(pending?0.65f:1f);
        boolean canOpen=!pending || Link.state==Link.STARTING;
        open.setEnabled(canOpen); open.setAlpha(canOpen?1f:0.65f);
        diagnostic.setText("Android " + Build.VERSION.RELEASE + "  ·  API " + Build.VERSION.SDK_INT
            + (target.version==null ? "" : "\nYanosik " + target.version)
            + (target.service==null ? "" : "\n" + target.service)
            + "\n\nPanel Y 1.1  ·  Nieoficjalny dodatek");
        Link.ui.removeCallbacks(deliver);
        if (wanted==Link.state && wanted!=NONE) Link.ui.postDelayed(deliver,160);
    }
    private void onToggle() {
        if (wanted!=NONE) return;
        localError=null;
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
        if (code==41 && asked) { asked=false; auto=true; if(resumed){auto=false;onToggle();} }
    }
    private void openY() {
        try {
            target=new Target(this);
            if (target.launch==null) {
                startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://play.google.com/store/apps/details?id="+Target.PKG)));
                return;
            }
            startActivity(target.launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            finish();
        } catch (RuntimeException e) {
            localError="Nie udało się otworzyć aplikacji. Uruchom ją z ekranu głównego.";
            render();
            Toast.makeText(this,localError,Toast.LENGTH_LONG).show();
        }
    }
}
