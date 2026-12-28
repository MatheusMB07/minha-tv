package br.minhatv.tela;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;

public class Video extends Activity {
    static final String INICIO = "https://m.youtube.com/";
    static final String SEMANA = "CAMSBAgDEAE%3D", HOJE = "EgQIAhAB";
    static final String AOVIVO = "EgJAAQ%3D%3D";
    static final int VERDE = 0xFF1B7A4B, ROXO = 0xFF6B3FA0, AZUL = 0xFF1F5FA8, LARANJA = 0xFFB5521B;
    static String ano() { return " " + java.util.Calendar.getInstance().get(java.util.Calendar.YEAR); }
    static final Object[][] ATALHOS = {
        {"Músicas mais tocadas", "músicas mais tocadas brasil" + ano(), null, ROXO}, {"Sertanejo", "música sertaneja", SEMANA, ROXO},
        {"Modão", "modão sertanejo as melhores", null, ROXO}, {"Pagode", "pagode ao vivo as melhores", null, ROXO},
        {"Futebol ao vivo", "futebol ao vivo", AOVIVO, VERDE}, {"Gols e melhores momentos", "futebol gols melhores momentos", SEMANA, VERDE},
        {"Notícias do futebol", "notícias futebol brasileiro", HOJE, VERDE}, {"Mesa redonda ao vivo", "debate futebol ao vivo", AOVIVO, VERDE},
        {"Notícias ao vivo", "jornal notícias ao vivo brasil", AOVIVO, AZUL}, {"Notícias de hoje", "jornal notícias", HOJE, AZUL},
        {"Rádio ao vivo", "rádio ao vivo música brasileira", AOVIVO, AZUL}, {"Podcasts", "podcast brasil", SEMANA, AZUL},
        {"Humor", "humor comédia brasil", SEMANA, LARANJA}, {"Receitas", "receita fácil", SEMANA, LARANJA},
        {"Churrasco", "churrasco receita", null, LARANJA}, {"Desenhos", "desenho infantil em português", null, LARANJA}};
    static final String GLOBO = "https://globoplay.globo.com/";
    static final String PC = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/%s Safari/537.36";
    private boolean globo, pc; private String agente;
    private FrameLayout meio; private LinearLayout atalhos;

    static boolean fim(String h, String d) { return h.equals(d) || h.endsWith("." + d); }

    void modoPc(boolean liga) {
        pc = liga; WebSettings s = web.getSettings();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("Chrome/([0-9.]+)").matcher(agente);
        s.setUserAgentString(liga ? String.format(PC, m.find() ? m.group(1) : "119.0.0.0") : null);
        s.setUseWideViewPort(liga); s.setLoadWithOverviewMode(liga); web.reload(); }

    private final java.util.List<TextView> abas = new java.util.ArrayList<TextView>();

    static String lista(String busca, String filtro) {
        return "https://m.youtube.com/results?hl=pt&gl=BR&search_query=" + Uri.encode(busca) + (filtro == null ? "" : "&sp=" + filtro); }

    void aba(TextView v, String url) {
        for (TextView t : abas) t.setBackground(caixa(t == v ? 0xFF2F6FED : 0xFF2A3750));
        atalhos.setVisibility(url == null && v == abas.get(0) ? View.VISIBLE : View.GONE);
        if (url != null) web.loadUrl(url); }

    private FrameLayout raiz;
    private LinearLayout conteudo;
    private WebView web;
    private View cheia;
    private WebChromeClient.CustomViewCallback cheiaFim;
    private Seta seta;
    private float x, y, vel;
    private int dx, dy;
    private long ultimo, setaAte;
    private boolean rodando;

    int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    class Seta extends View {
        final Path p = new Path(); final Paint a = new Paint(1), b = new Paint(1);
        Seta(Context c) { super(c);
            float u = dp(1.6f);
            p.moveTo(0, 0); p.lineTo(0, 17 * u); p.lineTo(4.5f * u, 13 * u); p.lineTo(7.5f * u, 19.5f * u);
            p.lineTo(10 * u, 18.3f * u); p.lineTo(7 * u, 12 * u); p.lineTo(12.5f * u, 12 * u); p.close();
            a.setColor(Color.WHITE); b.setColor(Color.BLACK); b.setStyle(Paint.Style.STROKE); b.setStrokeWidth(dp(2)); b.setStrokeJoin(Paint.Join.ROUND); }
        @Override protected void onDraw(Canvas c) { c.translate(dp(2), dp(2)); c.drawPath(p, b); c.drawPath(p, a); }
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        globo = "globoplay".equals(getIntent().getStringExtra("site"));
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        raiz = new FrameLayout(this); raiz.setBackgroundColor(Color.BLACK);
        conteudo = new LinearLayout(this); conteudo.setOrientation(LinearLayout.VERTICAL);
        LinearLayout barra = new LinearLayout(this); barra.setPadding(dp(8), dp(6), dp(8), dp(6)); barra.setBackgroundColor(0xFF0F1520);
        try { web = new WebView(this); }
        catch (Throwable t) { Toast.makeText(this, "Navegador interno indisponível", Toast.LENGTH_LONG).show(); finish(); return; }
        botao(barra, "Buscar", new View.OnClickListener() { public void onClick(View v) { buscar(); }});
        if (globo) {
            botao(barra, "Início", new View.OnClickListener() { public void onClick(View v) { web.loadUrl(GLOBO); }});
            botao(barra, "Recarregar", new View.OnClickListener() { public void onClick(View v) { web.reload(); }});
            botao(barra, "Trocar modo", new View.OnClickListener() { public void onClick(View v) { modoPc(!pc);
                Toast.makeText(Video.this, pc ? "Modo computador" : "Modo celular", Toast.LENGTH_SHORT).show(); }});
        } else {
        abas.add(botao(barra, "Atalhos", new View.OnClickListener() { public void onClick(View v) { aba((TextView) v, null); }}));
        abas.add(botao(barra, "Em alta", new View.OnClickListener() { public void onClick(View v) { aba((TextView) v, lista("brasil", SEMANA)); }}));
        abas.add(botao(barra, "Para você", new View.OnClickListener() { public void onClick(View v) { aba((TextView) v, INICIO); }}));
        }
        botao(barra, "Sair", new View.OnClickListener() { public void onClick(View v) { finish(); }});
        conteudo.addView(barra, new LinearLayout.LayoutParams(-1, -2));
        meio = new FrameLayout(this); meio.addView(web, new FrameLayout.LayoutParams(-1, -1));
        atalhos = new LinearLayout(this); atalhos.setOrientation(LinearLayout.VERTICAL); atalhos.setBackgroundColor(0xFF0F1520);
        atalhos.setPadding(dp(14), dp(10), dp(14), dp(14)); atalhos.setClickable(true);
        LinearLayout linha = null;
        for (int i = 0; i < ATALHOS.length; i++) {
            if (i % 4 == 0) { linha = new LinearLayout(this); atalhos.addView(linha, new LinearLayout.LayoutParams(-1, 0, 1)); }
            final Object[] a = ATALHOS[i];
            TextView t = new TextView(this); t.setText((String) a[0]); t.setTextColor(Color.WHITE); t.setTextSize(18); t.setGravity(Gravity.CENTER);
            t.setPadding(dp(8), dp(4), dp(8), dp(4)); t.setBackground(caixa((Integer) a[3]));
            t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { aba(null, lista((String) a[1], (String) a[2])); }});
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1); p.setMargins(dp(6), dp(6), dp(6), dp(6)); linha.addView(t, p);
        }
        meio.addView(atalhos, new FrameLayout.LayoutParams(-1, -1));
        conteudo.addView(meio, new LinearLayout.LayoutParams(-1, 0, 1));
        raiz.addView(conteudo, new FrameLayout.LayoutParams(-1, -1));
        seta = new Seta(this); raiz.addView(seta, new FrameLayout.LayoutParams(dp(28), dp(38)));
        setContentView(raiz);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false); s.setAllowFileAccess(false); s.setAllowContentAccess(false);
        web.setBackgroundColor(Color.BLACK);
        web.setWebViewClient(new WebViewClient() {
            public boolean shouldOverrideUrlLoading(WebView w, WebResourceRequest q) { return q.isForMainFrame() && shouldOverrideUrlLoading(w, q.getUrl().toString()); }
            @Override public boolean shouldOverrideUrlLoading(WebView w, String u) {
                Uri i = Uri.parse(u); String h = i.getHost();
                if (!"https".equals(i.getScheme()) || h == null) return true;
                if (globo) return !fim(h, "globo.com");
                return !(h.equals("youtube.com") || h.endsWith(".youtube.com") || h.equals("youtu.be") || h.equals("consent.google.com"));
            }
            @Override public void onReceivedError(WebView w, int c, String d, String u) {
                Toast.makeText(Video.this, "Sem conexão. Confira a internet e tente de novo.", Toast.LENGTH_LONG).show(); }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onPermissionRequest(final PermissionRequest q) {
                String h = q.getOrigin() == null ? null : q.getOrigin().getHost();
                boolean so = java.util.Arrays.equals(q.getResources(), new String[]{PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID});
                if (globo && so && h != null && fim(h, "globo.com")) q.grant(q.getResources()); else q.deny(); }
            @Override public void onShowCustomView(View v, CustomViewCallback cb) {
                if (cheia != null) { cb.onCustomViewHidden(); return; }
                cheia = v; cheiaFim = cb; v.setBackgroundColor(Color.BLACK);
                raiz.addView(v, 1, new FrameLayout.LayoutParams(-1, -1));
                conteudo.setVisibility(View.INVISIBLE); seta.setVisibility(View.GONE); setaAte = 0; }
            @Override public void onHideCustomView() { sairCheia(); }
        });
        raiz.post(new Runnable() { public void run() { x = raiz.getWidth() / 2f; y = raiz.getHeight() / 2f; mover(); }});
        agente = web.getSettings().getUserAgentString();
        if (globo) { atalhos.setVisibility(View.GONE); web.loadUrl(GLOBO); } else aba(abas.get(0), null);
    }

    void sairCheia() {
        if (cheia == null) return;
        raiz.removeView(cheia); cheia = null;
        conteudo.setVisibility(View.VISIBLE); seta.setVisibility(View.VISIBLE);
        WebChromeClient.CustomViewCallback c = cheiaFim; cheiaFim = null; if (c != null) c.onCustomViewHidden();
    }

    GradientDrawable caixa(int cor) { GradientDrawable g = new GradientDrawable(); g.setColor(cor); g.setCornerRadius(dp(8)); return g; }

    TextView botao(LinearLayout pai, String t, View.OnClickListener l) {
        TextView v = new TextView(this); v.setText(t); v.setTextColor(Color.WHITE); v.setTextSize(16);
        v.setPadding(dp(16), dp(8), dp(16), dp(8)); v.setSingleLine(true); v.setBackground(caixa(0xFF2A3750)); v.setOnClickListener(l);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2); p.rightMargin = dp(6); pai.addView(v, p); return v;
    }

    void mover() {
        x = Math.max(0, Math.min(raiz.getWidth() - dp(4), x)); y = Math.max(0, Math.min(raiz.getHeight() - dp(4), y));
        seta.setTranslationX(x); seta.setTranslationY(y);
    }

    private final Choreographer.FrameCallback quadro = new Choreographer.FrameCallback() {
        @Override public void doFrame(long n) {
            if (dx == 0 && dy == 0) { rodando = false; return; }
            float t = Math.min(0.05f, (n - ultimo) / 1e9f); ultimo = n;
            vel = Math.min(dp(1300), vel + dp(1500) * t);
            float px = vel * t;
            if (cheia == null && dy != 0 && atalhos.getVisibility() != View.VISIBLE) {
                int faixa = dp(24);
                boolean borda = dy > 0 ? y > raiz.getHeight() - faixa : (y < meio.getTop() + faixa && y >= meio.getTop());
                if (borda && web.canScrollVertically(dy)) { web.scrollBy(0, Math.round(dy * px)); x += dx * px; mover();
                    Choreographer.getInstance().postFrameCallback(this); return; }
            }
            x += dx * px; y += dy * px; mover();
            Choreographer.getInstance().postFrameCallback(this);
        }
    };

    void tocar(boolean baixo) {
        View alvo = cheia != null ? cheia : conteudo; long t = SystemClock.uptimeMillis();
        if (baixo) inicioToque = t;
        MotionEvent e = MotionEvent.obtain(inicioToque, t, baixo ? MotionEvent.ACTION_DOWN : MotionEvent.ACTION_UP, x + dp(2), y + dp(2), 0);
        e.setSource(InputDevice.SOURCE_TOUCHSCREEN); alvo.dispatchTouchEvent(e); e.recycle();
    }
    private long inicioToque;
    private boolean tocando;

    void js(String s) { web.evaluateJavascript("(function(){var v=document.querySelector('video');if(v){" + s + "}})()", null); }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        int k = e.getKeyCode(); boolean baixo = e.getAction() == KeyEvent.ACTION_DOWN, novo = baixo && e.getRepeatCount() == 0;
        if (k == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) { if (novo) js("v.paused?v.play():v.pause()"); return true; }
        boolean cima = k == KeyEvent.KEYCODE_DPAD_UP || k == KeyEvent.KEYCODE_DPAD_DOWN, lado = k == KeyEvent.KEYCODE_DPAD_LEFT || k == KeyEvent.KEYCODE_DPAD_RIGHT;
        boolean ok = k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER;
        if (!cima && !lado && !ok) return super.dispatchKeyEvent(e);
        if (cheia != null) {
            if (SystemClock.uptimeMillis() > setaAte && !tocando) {
                if (cima) { if (novo) mostrarSeta(); return true; }
                if (lado) { if (novo) js("v.currentTime+=" + (k == KeyEvent.KEYCODE_DPAD_LEFT ? -10 : 10)); return true; }
                if (novo) js("v.paused?v.play():v.pause()");
                return true;
            }
            mostrarSeta();
        }
        if (ok) {
            if (novo && !tocando) { tocando = true; tocar(true); }
            else if (!baixo && tocando) { tocando = false; tocar(false); }
            return true;
        }
        if (baixo && !novo) return true;
        int s = (k == KeyEvent.KEYCODE_DPAD_UP || k == KeyEvent.KEYCODE_DPAD_LEFT) ? -1 : 1;
        if (cima) dy = baixo ? s : 0; else dx = baixo ? s : 0;
        if (baixo && !rodando) { rodando = true; vel = dp(260); ultimo = System.nanoTime(); Choreographer.getInstance().postFrameCallback(quadro); }
        return true;
    }

    private final Runnable esconder = new Runnable() { public void run() { if (cheia != null) { seta.setVisibility(View.GONE); dx = dy = 0; } }};
    void mostrarSeta() { seta.setVisibility(View.VISIBLE); seta.bringToFront(); setaAte = SystemClock.uptimeMillis() + 5000; seta.removeCallbacks(esconder); seta.postDelayed(esconder, 5000); }

    @Override public void onBackPressed() {
        if (cheia != null) sairCheia();
        else if (globo) { if (web.canGoBack()) web.goBack(); else finish(); }
        else if (atalhos.getVisibility() == View.VISIBLE) finish();
        else if (String.valueOf(web.getUrl()).contains("/watch") && web.canGoBack()) web.goBack();
        else aba(abas.get(0), null); }
    @Override protected void onPause() { super.onPause(); dx = dy = 0; if (web != null) { js("v.pause()"); web.onPause(); } }
    @Override protected void onResume() { super.onResume(); if (web != null) web.onResume(); }
    @Override protected void onDestroy() { if (web != null) { meio.removeView(web); web.destroy(); } super.onDestroy(); }

    void buscar() {
        dx = dy = 0;
        final StringBuilder q = new StringBuilder(); final String[] t = "a b c d e f g h i j k l m n o p q r s t u v w x y z 0 1 2 3 4 5 6 7 8 9".split(" ");
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setPadding(dp(20), dp(12), dp(20), dp(8));
        final TextView txt = new TextView(this); txt.setTextSize(22); txt.setTextColor(Color.WHITE); txt.setText("_"); txt.setSingleLine(true); l.addView(txt);
        GridView g = new GridView(this); g.setNumColumns(9); g.setPadding(0, dp(10), 0, 0); g.setSelector(caixa(0xFF2F6FED));
        g.setAdapter(new ArrayAdapter<String>(this, 0, t) { @Override public View getView(int i, View v, ViewGroup p) {
            TextView c = v == null ? new TextView(Video.this) : (TextView) v; c.setText(t[i]); c.setTextSize(20); c.setTextColor(Color.WHITE);
            c.setGravity(Gravity.CENTER); c.setLayoutParams(new AbsListView.LayoutParams(-1, dp(44))); return c; }});
        l.addView(g, new LinearLayout.LayoutParams(-1, dp(190)));
        final AlertDialog d = new AlertDialog.Builder(this).setView(l).setPositiveButton("Buscar", null).setNeutralButton("Espaço", null).setNegativeButton("Apagar", null).create();
        g.setOnItemClickListener(new AdapterView.OnItemClickListener() { public void onItemClick(AdapterView<?> p, View v, int i, long id) { q.append(t[i]); txt.setText(q + "_"); }});
        d.show(); g.requestFocus();
        d.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            String s = q.toString().trim(); if (s.length() == 0) return; d.dismiss(); aba(null, lista(s, null)); }});
        d.getButton(DialogInterface.BUTTON_NEUTRAL).setOnClickListener(new View.OnClickListener() { public void onClick(View v) { q.append(' '); txt.setText(q + "_"); }});
        d.getButton(DialogInterface.BUTTON_NEGATIVE).setOnClickListener(new View.OnClickListener() { public void onClick(View v) { if (q.length() > 0) q.setLength(q.length() - 1); txt.setText(q + "_"); }});
    }
}
