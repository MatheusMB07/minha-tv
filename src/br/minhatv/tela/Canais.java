package br.minhatv.tela;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import java.util.*;

/** TV aberta: lista de canais; cada um abre em tela cheia. Cima/baixo troca de canal. */
public class Canais extends Activity {
    static final String PADRAO = "SBT|https://www.sbt.com.br/ao-vivo|1F5FA8|5000\nBand|https://www.band.com.br/ao-vivo/bandeirantes|1B7A4B\n"
        + "SBT News|https://www.youtube.com/@SBTNews/live|1F5FA8\nRecord News|https://www.youtube.com/@recordnews/live|3A4A8C\n"
        + "CNN Brasil|https://www.youtube.com/@CNNbrasil/live|A8323A\nTV Aparecida|https://www.youtube.com/@tvaparecida/live|2E6E8E\n";
    static final String AMPLIAR = "(function(){function s(e,k,v){e.style.setProperty(k,v,'important')}var a=null;"
        + "if(location.hostname.indexOf('youtube.com')>=0)a=document.querySelector('#movie_player')||document.querySelector('#player-container-id');"
        + "else{var m=0,b=0,l=document.querySelectorAll('video,iframe');for(var i=0;i<l.length;i++){var r=l[i].getBoundingClientRect(),q=r.width/(r.height||1);"
        + "z=r.width*r.height*(l[i].tagName=='VIDEO'||/player|youtube|spalla|embed|live|stream/i.test(l[i].src||'')&&!/googlesyndication|doubleclick/i.test(l[i].src||'')?20:1);if(r.width>=200&&q>1.25&&q<2.7&&z>m){m=z;a=l[i];b=z>r.width*r.height}}if(a&&!b&&(window.__rol||0)<12)a=null}"
        + "if(!a){if(location.hostname.indexOf('youtube.com')<0){var n=window.__rol=(window.__rol||0)+1;window.scrollTo(0,(n%5)*window.innerHeight*0.5);}return 'nao'}"
        + "if(a.tagName=='IFRAME'&&/[?&]muted=1/.test(a.src)&&!window.__som){window.__som=1;a.src=a.src.replace(/([?&])muted=1/,'$1muted=0')}for(var c=a,p=a.parentElement;p&&p!==document.documentElement;c=p,p=p.parentElement){"
        + "for(var j=0;j<p.children.length;j++){var o=p.children[j];if(o!==c&&!/^(SCRIPT|STYLE|LINK)$/.test(o.tagName))s(o,'visibility','hidden')}"
        + "['translate','rotate','scale','backdrop-filter','animation','transition'].forEach(function(k){s(p,k,'none')});s(p,'container-type','normal');s(p,'-webkit-mask-image','none');s(p,'clip-path','none');s(p,'clip','auto');s(p,'transform-style','flat');s(p,'content-visibility','visible');s(p,'opacity','1');s(p,'visibility','visible');if(getComputedStyle(p).position=='static')s(p,'position','relative');"
        + "s(p,'transform','none');s(p,'filter','none');s(p,'contain','none');s(p,'perspective','none');s(p,'will-change','auto');s(p,'overflow','visible');s(p,'z-index','2147483646')}"
        + "s(document.documentElement,'overflow','hidden');var f={position:'fixed',top:'0',left:'0',right:'auto',bottom:'auto',width:'100vw',height:'100vh','max-width':'none','max-height':'none',"
        + "'min-height':'0',margin:'0',padding:'0','z-index':'2147483647',background:'#000',transform:'none',visibility:'visible'};for(var k in f)s(a,k,f[k]);"
        + "var g=a.getBoundingClientRect();if(Math.abs(g.top)>1||Math.abs(g.left)>1){s(a,'top',(-g.top)+'px');s(a,'left',(-g.left)+'px')}"
        + "var v=a.tagName=='VIDEO'?a:(a.querySelector?a.querySelector('video'):null);if(v){s(v,'object-fit','contain');if(v!==a){s(v,'width','100%');s(v,'height','100%');s(v,'top','0');s(v,'left','0')}"
        + "if(!window.__tvok){v.muted=false;if(v.paused){var z=v.play();if(z&&z.catch)z.catch(function(){})}else window.__tvok=1}}"
        + "else if(location.hostname.indexOf('youtube.com')>=0)return 'nao';return 'ok'})()";

    private final List<String[]> canais = new ArrayList<String[]>();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private FrameLayout raiz; private LinearLayout menu; private GridView grade; private WebView web;
    private TextView capa, faixa; private View seta; private float x, y; private long setaAte, abriu; private int atual = -1; private boolean pronto;

    int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    GradientDrawable caixa(int cor, int borda) { GradientDrawable g = new GradientDrawable(); g.setColor(cor); g.setCornerRadius(dp(12)); if (borda != 0) g.setStroke(dp(5), borda); return g; }

    boolean ler(String t) {
        List<String[]> n = new ArrayList<String[]>();
        for (String l : t.split("\n")) { String[] c = l.trim().split("\\|");
            if ((c.length == 3 || c.length == 4 && c[3].matches("[0-9]{1,5}")) && c[1].startsWith("https://") && c[2].matches("[0-9A-Fa-f]{6}") && c[0].length() > 0) n.add(c); }
        if (n.isEmpty()) return false;
        canais.clear(); canais.addAll(n); return true;
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        final SharedPreferences sp = getSharedPreferences("canais", 0);
        if (!ler(sp.getString("lista2", PADRAO))) ler(PADRAO);
        raiz = new FrameLayout(this); raiz.setBackgroundColor(Color.BLACK);
        try { web = new WebView(this); } catch (Throwable t) { Toast.makeText(this, "Navegador interno indisponível", Toast.LENGTH_LONG).show(); finish(); return; }
        prepararWeb(); raiz.addView(web, new FrameLayout.LayoutParams(-1, -1));

        capa = new TextView(this); capa.setGravity(Gravity.CENTER); capa.setTextSize(34); capa.setTextColor(Color.WHITE); capa.setBackgroundColor(0xFF0F1520); capa.setVisibility(View.GONE);
        raiz.addView(capa, new FrameLayout.LayoutParams(-1, -1));
        faixa = new TextView(this); faixa.setTextSize(22); faixa.setTextColor(Color.WHITE); faixa.setPadding(dp(24), dp(12), dp(24), dp(12)); faixa.setBackground(caixa(0xDD0F1520, 0)); faixa.setVisibility(View.GONE);
        FrameLayout.LayoutParams f = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL); f.bottomMargin = dp(30); raiz.addView(faixa, f);
        seta = new View(this); GradientDrawable bola = new GradientDrawable(); bola.setShape(GradientDrawable.OVAL); bola.setColor(0xCCFFFFFF); bola.setStroke(dp(3), Color.BLACK); seta.setBackground(bola); seta.setVisibility(View.GONE);
        raiz.addView(seta, new FrameLayout.LayoutParams(dp(24), dp(24)));

        menu = new LinearLayout(this); menu.setOrientation(LinearLayout.VERTICAL); menu.setBackgroundColor(0xFF0F1520); menu.setPadding(dp(40), dp(24), dp(40), dp(10));
        TextView t = new TextView(this); t.setText("TV aberta: escolha o canal"); t.setTextSize(28); t.setTextColor(Color.WHITE); menu.addView(t);
        grade = new GridView(this); grade.setNumColumns(3); grade.setHorizontalSpacing(dp(16)); grade.setVerticalSpacing(dp(16)); grade.setPadding(dp(6), dp(18), dp(6), dp(18)); grade.setClipToPadding(false);
        grade.setDrawSelectorOnTop(true); grade.setSelector(caixa(0x22FFFFFF, Color.WHITE)); grade.setVerticalScrollBarEnabled(false);
        final BaseAdapter ad = new BaseAdapter() {
            public int getCount() { return canais.size(); } public Object getItem(int i) { return canais.get(i); } public long getItemId(int i) { return i; }
            public View getView(int i, View v, ViewGroup p) { TextView c = v == null ? new TextView(Canais.this) : (TextView) v; String[] k = canais.get(i);
                c.setText(k[0]); c.setTextSize(28); c.setTextColor(Color.WHITE); c.setGravity(Gravity.CENTER); c.setBackground(caixa(0xFF000000 | Integer.parseInt(k[2], 16), 0));
                c.setLayoutParams(new AbsListView.LayoutParams(-1, dp(96))); return c; }};
        grade.setAdapter(ad);
        grade.setOnItemClickListener(new AdapterView.OnItemClickListener() { public void onItemClick(AdapterView<?> p, View v, int i, long id) { abrir(i); }});
        menu.addView(grade, new LinearLayout.LayoutParams(-1, 0, 1));
        raiz.addView(menu, new FrameLayout.LayoutParams(-1, -1));
        setContentView(raiz); grade.requestFocus();

        new Thread() { @Override public void run() { try {
            final String n = new String(Atualizador.baixar(Atualizador.NUVEM + "canais2.txt", 20000, 8000), "UTF-8");
            ui.post(new Runnable() { public void run() { if (isFinishing() || atual >= 0) return; if (ler(n)) { sp.edit().putString("lista2", n).apply(); ad.notifyDataSetChanged(); } }});
        } catch (Exception e) { } }}.start();
    }

    void prepararWeb() {
        WebSettings s = web.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false); s.setAllowContentAccess(false); web.setBackgroundColor(Color.BLACK); web.setFocusable(false);
        web.setWebViewClient(new WebViewClient() {
            public boolean shouldOverrideUrlLoading(WebView w, WebResourceRequest q) {
                if (!q.isForMainFrame()) return false;
                if (!"https".equals(q.getUrl().getScheme())) return true;
                return q.hasGesture() && !igual(q.getUrl().getHost()); }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onPermissionRequest(PermissionRequest q) {
                if (Arrays.equals(q.getResources(), new String[]{PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID})) q.grant(q.getResources()); else q.deny(); }
            @Override public Bitmap getDefaultVideoPoster() { return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888); }
        });
    }

    boolean igual(String h) { if (atual < 0 || h == null) return false; String c = Uri.parse(canais.get(atual)[1]).getHost(); if (c.startsWith("www.")) c = c.substring(4); return Video.fim(h, c); }

    void abrir(int i) {
        atual = (i + canais.size()) % canais.size(); pronto = false; passo = 0; abriu = SystemClock.uptimeMillis(); setaAte = 0; seta.setVisibility(View.GONE);
        capa.setText(canais.get(atual)[0] + "\n\nAbrindo..."); capa.setVisibility(View.VISIBLE); menu.setVisibility(View.GONE); faixa.setVisibility(View.GONE);
        raiz.setFocusableInTouchMode(true); raiz.requestFocus();
        web.loadUrl(canais.get(atual)[1]); ui.removeCallbacks(clique); ui.removeCallbacks(vigia); ui.postDelayed(vigia, 2500);
    }

    private final Runnable vigia = new Runnable() { public void run() {
        if (atual < 0) return; final int canal = atual;
        web.evaluateJavascript(AMPLIAR, new ValueCallback<String>() { public void onReceiveValue(String r) {
            if (canal != atual) return; long t = SystemClock.uptimeMillis() - abriu;
            if (r != null && r.contains("ok")) { if (!pronto) { pronto = true; String[] c = canais.get(atual);
                if (c.length == 4) { ui.postDelayed(clique, Integer.parseInt(c[3])); return; }
                capa.setVisibility(View.GONE); avisar(canais.get(atual)[0] + "     ▲▼ troca de canal     Voltar: lista", 6000); } }
            else if (!pronto && t > 60000) { pronto = true; capa.setVisibility(View.GONE); avisar(canais.get(atual)[0] + " não está ao vivo agora. Aperte ▲ ou ▼ para outro canal.", 15000); }
        }});
        ui.postDelayed(this, pronto ? 5000 : 1500);
    }};

    /** Da o play sozinho nos canais que abrem parados (4o campo da lista = espera em ms). Repete o toque a cada 9 s ate sair som. */
    private int passo;
    private final Runnable clique = new Runnable() { public void run() { if (atual < 0) return;
        boolean som = ((android.media.AudioManager) getSystemService(AUDIO_SERVICE)).isMusicActive();
        if (som || passo > 75) { mostrar(); return; }
        if (passo++ % 9 == 0) tocar(raiz.getWidth() / 2f, raiz.getHeight() / 2f);
        ui.postDelayed(this, 1000); }};
    void mostrar() { ui.removeCallbacks(clique); capa.setVisibility(View.GONE); avisar(canais.get(atual)[0] + "     ▲▼ troca de canal     Voltar: lista", 6000); }

    private final Runnable some = new Runnable() { public void run() { faixa.setVisibility(View.GONE); }};
    void avisar(String t, int ms) { faixa.setText(t); faixa.setVisibility(View.VISIBLE); faixa.bringToFront(); ui.removeCallbacks(some); ui.postDelayed(some, ms); }

    private final Runnable tiraSeta = new Runnable() { public void run() { seta.setVisibility(View.GONE); }};
    void comSeta() { if (seta.getVisibility() != View.VISIBLE) { x = raiz.getWidth() / 2f; y = raiz.getHeight() / 2f; }
        seta.setVisibility(View.VISIBLE); seta.bringToFront(); setaAte = SystemClock.uptimeMillis() + 7000; ui.removeCallbacks(tiraSeta); ui.postDelayed(tiraSeta, 7000); }

    void tocar(float a, float b) { long t = SystemClock.uptimeMillis();
        MotionEvent e = MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, a, b, 0); e.setSource(InputDevice.SOURCE_TOUCHSCREEN); web.dispatchTouchEvent(e); e.recycle();
        e = MotionEvent.obtain(t, t + 60, MotionEvent.ACTION_UP, a, b, 0); e.setSource(InputDevice.SOURCE_TOUCHSCREEN); web.dispatchTouchEvent(e); e.recycle(); }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        if (atual < 0) return super.dispatchKeyEvent(e);
        int k = e.getKeyCode(); boolean baixo = e.getAction() == KeyEvent.ACTION_DOWN, novo = baixo && e.getRepeatCount() == 0;
        boolean cima = k == KeyEvent.KEYCODE_DPAD_UP, desce = k == KeyEvent.KEYCODE_DPAD_DOWN, esq = k == KeyEvent.KEYCODE_DPAD_LEFT, dir = k == KeyEvent.KEYCODE_DPAD_RIGHT;
        boolean ok = k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER, mais = k == KeyEvent.KEYCODE_CHANNEL_UP || k == KeyEvent.KEYCODE_PAGE_UP, menos = k == KeyEvent.KEYCODE_CHANNEL_DOWN || k == KeyEvent.KEYCODE_PAGE_DOWN;
        if (!(cima || desce || esq || dir || ok || mais || menos)) return super.dispatchKeyEvent(e);
        if (!baixo) return true;
        boolean com = SystemClock.uptimeMillis() < setaAte;
        if (mais || menos) { if (novo) abrir(atual + (mais ? 1 : -1)); }
        else if (ok) { if (novo) { if (pronto && capa.getVisibility() == View.VISIBLE) mostrar(); if (com) { tocar(x + dp(12), y + dp(12)); comSeta(); } else tocar(raiz.getWidth() / 2f, raiz.getHeight() / 2f); } }
        else if (!com && (cima || desce)) { if (novo) abrir(atual + (cima ? 1 : -1)); }
        else { comSeta(); int p = dp(e.getRepeatCount() > 3 ? 34 : 18);
            x = Math.max(0, Math.min(raiz.getWidth() - dp(24), x + (dir ? p : esq ? -p : 0))); y = Math.max(0, Math.min(raiz.getHeight() - dp(24), y + (desce ? p : cima ? -p : 0)));
            seta.setTranslationX(x); seta.setTranslationY(y); }
        return true;
    }

    @Override public void onBackPressed() {
        if (atual < 0) { finish(); return; }
        int i = atual; atual = -1; ui.removeCallbacks(clique); ui.removeCallbacks(vigia); web.loadUrl("about:blank"); capa.setVisibility(View.GONE); faixa.setVisibility(View.GONE); seta.setVisibility(View.GONE);
        menu.setVisibility(View.VISIBLE); menu.bringToFront(); grade.requestFocus(); grade.setSelection(i); }
    @Override protected void onPause() { super.onPause(); ui.removeCallbacks(clique); ui.removeCallbacks(vigia); if (web != null) web.onPause(); }
    @Override protected void onStop() { super.onStop(); if (atual >= 0 && web != null) web.loadUrl("about:blank"); }
    @Override protected void onRestart() { super.onRestart(); if (atual >= 0) abrir(atual); }
    @Override protected void onResume() { super.onResume(); if (web != null) web.onResume(); if (atual >= 0) { ui.removeCallbacks(vigia); ui.postDelayed(vigia, 1500); if (pronto && capa.getVisibility() == View.VISIBLE) ui.postDelayed(clique, 2000); } }
    @Override protected void onDestroy() { ui.removeCallbacksAndMessages(null); if (web != null) { raiz.removeView(web); web.destroy(); } super.onDestroy(); }
}
