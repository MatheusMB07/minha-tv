package br.minhatv.tela;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.text.format.Formatter;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.text.Collator;
import java.util.*;

public class Tela extends Activity {
    static class App { String nome, pacote; ComponentName alvo; Drawable icone; int ordem; }

    private final List<App> apps = new ArrayList<App>();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private Lista lista;
    private GridView grade;
    private int geracao = 0;

    private final BroadcastReceiver mudou = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { carregar(); }
    };

    int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    GradientDrawable caixa(int cor, int borda) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(cor); g.setCornerRadius(dp(10));
        if (borda != 0) g.setStroke(dp(3), borda);
        return g;
    }

    StateListDrawable foco() {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_focused}, caixa(0xFF2F6FED, 0xFFFFFFFF));
        s.addState(new int[]{android.R.attr.state_pressed}, caixa(0xFF2F6FED, 0xFFFFFFFF));
        s.addState(new int[]{}, caixa(0xFF1E2736, 0));
        return s;
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout raiz = new LinearLayout(this);
        raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setBackgroundColor(0xFF0F1520);
        raiz.setPadding(dp(40), dp(24), dp(40), dp(8));

        LinearLayout topo = new LinearLayout(this);
        topo.setGravity(Gravity.CENTER_VERTICAL);
        TextClock hora = new TextClock(this);
        hora.setFormat24Hour("HH:mm"); hora.setFormat12Hour("HH:mm");
        hora.setTextSize(30); hora.setTextColor(Color.WHITE);
        topo.addView(hora, new LinearLayout.LayoutParams(0, -2, 1));
        botao(topo, "Atualizar sistema", new View.OnClickListener() { public void onClick(View v) { new Atualizador(Tela.this).iniciar(); }});
        botao(topo, "Configurações", new View.OnClickListener() { public void onClick(View v) {
            abrir(new Intent(android.provider.Settings.ACTION_SETTINGS)); }});
        botao(topo, "Conta Google", new View.OnClickListener() { public void onClick(View v) { contaGoogle(); }});
        botao(topo, "Desenvolvedor", new View.OnClickListener() { public void onClick(View v) { desenvolvedor(); }});
        botao(topo, "Sobre a box", new View.OnClickListener() { public void onClick(View v) { sobre(); }});
        raiz.addView(topo, new LinearLayout.LayoutParams(-1, -2));

        grade = new GridView(this);
        grade.setNumColumns(5);
        grade.setHorizontalSpacing(dp(14)); grade.setVerticalSpacing(dp(14));
        grade.setPadding(dp(4), dp(20), dp(4), dp(20)); grade.setClipToPadding(false);
        grade.setSelector(caixa(0xFF2F6FED, 0xFFFFFFFF));
        grade.setVerticalScrollBarEnabled(false);
        lista = new Lista(); grade.setAdapter(lista);
        grade.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> p, View v, int i, long id) {
                if (apps.get(i).ordem == -1) { abrir(new Intent(Tela.this, Canais.class)); return; }
                if (apps.get(i).pacote.equals(getPackageName())) { abrir(new Intent(Tela.this, Video.class).putExtra("site", apps.get(i).ordem == 2 ? "globoplay" : "youtube")); return; }
                abrir(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                    .setComponent(apps.get(i).alvo).addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)); }});
        grade.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            public boolean onItemLongClick(AdapterView<?> p, View v, int i, long id) {
                abrir(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + apps.get(i).pacote))); return true; }});
        raiz.addView(grade, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(raiz);
        grade.requestFocus();

        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_PACKAGE_ADDED); f.addAction(Intent.ACTION_PACKAGE_REMOVED);
        f.addAction(Intent.ACTION_PACKAGE_CHANGED); f.addDataScheme("package");
        registerReceiver(mudou, f);
        carregar();
    }

    @Override protected void onDestroy() { unregisterReceiver(mudou); geracao++; super.onDestroy(); }
    @Override public void onBackPressed() { }

    void botao(LinearLayout pai, String t, View.OnClickListener l) {
        TextView v = new TextView(this);
        v.setText(t); v.setTextSize(16); v.setTextColor(Color.WHITE);
        v.setPadding(dp(12), dp(10), dp(12), dp(10));
        v.setBackground(foco()); v.setFocusable(true); v.setClickable(true);
        v.setOnClickListener(l);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.leftMargin = dp(8); pai.addView(v, p);
    }

    boolean abrir(Intent i) {
        try { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return true; }
        catch (Exception e) { Toast.makeText(this, "Não abriu: " + e.getClass().getSimpleName(), Toast.LENGTH_LONG).show(); return false; }
    }

    static int ordem(String p) {
        if (p.contains("youtube")) return 0;
        if (p.startsWith("com.netflix")) return 1;
        if (p.contains("globo")) return 2;
        return 9;
    }

    void carregar() {
        final int minha = ++geracao;
        new Thread() { @Override public void run() {
            PackageManager pm = getPackageManager();
            final Map<String, App> m = new LinkedHashMap<String, App>();
            for (String cat : new String[]{Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER}) {
                Set<String> antes = new HashSet<String>(); for (App a : m.values()) antes.add(a.pacote);
                for (ResolveInfo r : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(cat), 0)) {
                    ActivityInfo ai = r.activityInfo;
                    if (ai.packageName.equals(getPackageName()) || ai.packageName.equals("com.google.android.youtube.tv") || antes.contains(ai.packageName)) continue;
                    try {
                        App a = new App();
                        a.pacote = ai.packageName; a.alvo = new ComponentName(ai.packageName, ai.name);
                        a.nome = String.valueOf(r.loadLabel(pm)); a.icone = r.loadIcon(pm); a.ordem = ordem(a.pacote);
                        m.put(ai.packageName + "/" + ai.name, a);
                    } catch (Throwable t) { }
                }
            }
            App yt = new App(); yt.nome = "YouTube"; yt.pacote = getPackageName(); yt.ordem = 0; yt.icone = getResources().getDrawable(R.drawable.video, null);
            m.put("yt", yt);
            App tv = new App(); tv.nome = "TV aberta"; tv.pacote = getPackageName(); tv.ordem = -1; tv.icone = getResources().getDrawable(R.drawable.canais, null);
            m.put("tv", tv);
            App gp = new App(); gp.nome = "Globoplay"; gp.pacote = getPackageName(); gp.ordem = 2; gp.icone = getResources().getDrawable(R.drawable.novelas, null);
            m.put("gp", gp);
            final List<App> novo = new ArrayList<App>(m.values());
            final Collator c = Collator.getInstance(new Locale("pt", "BR"));
            Collections.sort(novo, new Comparator<App>() { public int compare(App x, App y) {
                return x.ordem != y.ordem ? x.ordem - y.ordem : c.compare(x.nome, y.nome); }});
            ui.post(new Runnable() { public void run() {
                if (minha != geracao) return;
                apps.clear(); apps.addAll(novo); lista.notifyDataSetChanged(); }});
        }}.start();
    }

    class Lista extends BaseAdapter {
        public int getCount() { return apps.size(); }
        public Object getItem(int i) { return apps.get(i); }
        public long getItemId(int i) { return i; }
        public View getView(int i, View v, ViewGroup p) {
            LinearLayout l = (LinearLayout) v;
            if (l == null) {
                l = new LinearLayout(Tela.this); l.setOrientation(LinearLayout.VERTICAL); l.setGravity(Gravity.CENTER);
                l.setPadding(dp(8), dp(12), dp(8), dp(12));
                l.setLayoutParams(new AbsListView.LayoutParams(-1, dp(124)));
                FrameLayout f = new FrameLayout(Tela.this); f.setBackground(caixa(0x332E3D55, 0));
                ImageView im = new ImageView(Tela.this); f.addView(im, new FrameLayout.LayoutParams(dp(60), dp(60)));
                l.addView(f, new LinearLayout.LayoutParams(dp(60), dp(60)));
                TextView t = new TextView(Tela.this); t.setTextColor(Color.WHITE); t.setTextSize(15);
                t.setSingleLine(true); t.setEllipsize(android.text.TextUtils.TruncateAt.END); t.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(-1, -2); q.topMargin = dp(8);
                l.addView(t, q);
            }
            App a = apps.get(i);
            ((ImageView) ((FrameLayout) l.getChildAt(0)).getChildAt(0)).setImageDrawable(a.icone);
            ((TextView) l.getChildAt(1)).setText(a.nome);
            return l;
        }
    }

    /** Conta Google sem passar pela lista de contas das Configuracoes, que trava nesta box. */
    void contaGoogle() {
        String[] n = {"Entrar com uma conta", "Ver ou remover contas", "Play Services (limpar dados)", "Play Store (limpar dados)", "App Configurações (limpar dados)"};
        new AlertDialog.Builder(this).setTitle("Conta Google").setItems(n, new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int i) {
            if (i == 0) entrarGoogle();
            else if (i == 1) abrir(new Intent(android.provider.Settings.ACTION_SYNC_SETTINGS));
            else abrir(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + (i == 2 ? "com.google.android.gms" : i == 3 ? "com.android.vending" : "com.android.settings"))));
        }}).setNegativeButton("Fechar", null).show();
    }
    void entrarGoogle() {
        Toast.makeText(this, "Abrindo o login do Google...", Toast.LENGTH_LONG).show();
        try { android.accounts.AccountManager.get(this).addAccount("com.google", null, null, null, this, new android.accounts.AccountManagerCallback<Bundle>() {
            public void run(android.accounts.AccountManagerFuture<Bundle> f) { if (isFinishing()) return; String m;
                try { f.getResult(); m = "Conta adicionada. Abra a Play Store."; }
                catch (android.accounts.OperationCanceledException e) { m = "O login foi fechado antes de terminar."; }
                catch (Throwable e) { m = "O login do Google não abriu.\n\n" + e; }
                new AlertDialog.Builder(Tela.this).setTitle("Conta Google").setMessage(m).setPositiveButton("Fechar", null).show(); }}, null);
        } catch (Throwable e) { new AlertDialog.Builder(this).setTitle("Conta Google").setMessage("O login do Google não abriu.\n\n" + e).setPositiveButton("Fechar", null).show(); }
    }

    void desenvolvedor() {
        final List<Intent> op = new ArrayList<Intent>();
        op.add(new Intent(android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));
        String[][] c = {{"com.android.settings", "com.android.settings.Settings$DevelopmentSettingsActivity"},
            {"com.android.settings", "com.android.settings.DevelopmentSettings"},
            {"com.android.tv.settings", "com.android.tv.settings.system.development.DevelopmentActivity"},
            {"com.android.tv.settings", "com.android.tv.settings.system.DeveloperOptionsActivity"}};
        for (String[] x : c) op.add(new Intent().setClassName(x[0], x[1]));
        String[] n = {"Caminho 1", "Caminho 2", "Caminho 3", "Caminho 4", "Caminho 5"};
        new AlertDialog.Builder(this).setTitle("Abrir menu escondido (tente um por um)")
            .setItems(n, new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int i) { abrir(op.get(i)); }})
            .setNegativeButton("Fechar", null).show();
    }

    static String ler(String arq) {
        StringBuilder s = new StringBuilder();
        try { BufferedReader r = new BufferedReader(new FileReader(arq)); String l;
            while ((l = r.readLine()) != null) s.append(l).append('\n'); r.close();
        } catch (Exception e) { }
        return s.toString();
    }

    static String linha(String t, String chave) {
        for (String l : t.split("\n")) if (l.startsWith(chave)) return l.replaceAll("\\s+", " ");
        return chave + ": ?";
    }

    void sobre() {
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        ((ActivityManager) getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(mi);
        StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
        String mem = ler("/proc/meminfo"), cpu = ler("/proc/cpuinfo");
        StringBuilder s = new StringBuilder();
        s.append("Android informado: ").append(Build.VERSION.RELEASE).append("  |  nível real (SDK): ").append(Build.VERSION.SDK_INT).append("\n");
        s.append("Memória (kernel): ").append(linha(mem, "MemTotal")).append("\n");
        s.append("Memória livre agora: ").append(Formatter.formatFileSize(this, mi.availMem)).append(" de ").append(Formatter.formatFileSize(this, mi.totalMem)).append("\n");
        s.append("Espaço livre: ").append(Formatter.formatFileSize(this, fs.getAvailableBytes())).append(" de ").append(Formatter.formatFileSize(this, fs.getTotalBytes())).append("\n");
        s.append("Chip: ").append(linha(cpu, "Hardware")).append("  |  placa: ").append(Build.BOARD).append(" / ").append(Build.HARDWARE).append("\n");
        s.append("Núcleos: ").append(Runtime.getRuntime().availableProcessors()).append("  |  tipo: ").append(Arrays.toString(Build.SUPPORTED_ABIS)).append("\n\nPacotes instalados:\n");
        List<String> ps = new ArrayList<String>();
        for (ApplicationInfo a : getPackageManager().getInstalledApplications(0))
            ps.add(((a.flags & ApplicationInfo.FLAG_SYSTEM) != 0 ? "" : "* ") + a.packageName);
        Collections.sort(ps);
        for (String p : ps) s.append(p).append("\n");
        TextView t = new TextView(this); t.setText(s); t.setTextSize(14); t.setTextColor(Color.WHITE); t.setPadding(dp(24), dp(12), dp(24), dp(12));
        ScrollView sv = new ScrollView(this); sv.addView(t); sv.setFocusable(true);
        new AlertDialog.Builder(this).setTitle("Sobre a box").setView(sv).setPositiveButton("Fechar", null).show();
        sv.requestFocus();
    }
}
