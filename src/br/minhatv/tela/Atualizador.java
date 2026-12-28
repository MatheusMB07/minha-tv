package br.minhatv.tela;

import android.app.*;
import android.content.*;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

class Atualizador {
    private final Activity a; private final Handler ui = new Handler(Looper.getMainLooper());
    static final String NUVEM = "https://raw.githubusercontent.com/MatheusMB07/minha-tv/main/";
    private ProgressDialog espera; private volatile boolean cancelado;
    Atualizador(Activity a) { this.a = a; }

    static byte[] baixar(String url, int limite, int tempo) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection(Proxy.NO_PROXY);
        c.setConnectTimeout(tempo); c.setReadTimeout(Math.max(tempo, 4000)); c.setInstanceFollowRedirects(false); c.setUseCaches(false);
        try {
            if (c.getResponseCode() != 200) throw new IOException("resposta");
            InputStream i = c.getInputStream(); ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[8192]; int n;
            while ((n = i.read(b)) > 0) { o.write(b, 0, n); if (o.size() > limite) throw new IOException("grande"); }
            return o.toByteArray();
        } finally { c.disconnect(); }
    }

    static List<String> vizinhos() throws SocketException {
        List<String> r = new ArrayList<String>();
        for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces()))
            for (InetAddress e : Collections.list(n.getInetAddresses()))
                if (e instanceof Inet4Address && e.isSiteLocalAddress()) {
                    String ip = e.getHostAddress(), base = ip.substring(0, ip.lastIndexOf('.') + 1);
                    for (int k = 1; k < 255; k++) if (!(base + k).equals(ip)) r.add(base + k);
                }
        return r;
    }

    void iniciar() {
        espera = ProgressDialog.show(a, "Atualizar sistema", "Procurando versão nova...", true, true,
            new DialogInterface.OnCancelListener() { public void onCancel(DialogInterface d) { cancelado = true; }});
        new Thread() { @Override public void run() {
            try {
                final String[] achado = {null}; final int[] versao = {0};
                try {
                    String t = new String(baixar(NUVEM + "versao.txt", 100, 10000), "US-ASCII").trim();
                    if (t.matches("\\d{1,6}")) { versao[0] = Integer.parseInt(t); achado[0] = NUVEM; }
                } catch (Exception e) { }
                if (cancelado) return;
                if (achado[0] == null) {
                ExecutorService ex = Executors.newFixedThreadPool(24);
                for (final String ip : vizinhos()) ex.execute(new Runnable() { public void run() {
                    if (achado[0] != null || cancelado) return;
                    try { Socket s = new Socket(); try { s.connect(new InetSocketAddress(ip, 8080), 700); } finally { s.close(); }
                        String t = new String(baixar("http://" + ip + ":8080/versao", 100, 3000), "US-ASCII").trim();
                        if (t.matches("MINHATV \\d{1,6}")) synchronized (achado) { if (achado[0] == null) { versao[0] = Integer.parseInt(t.substring(8)); achado[0] = "http://" + ip + ":8080/"; } }
                    } catch (Exception e) { } }});
                ex.shutdown(); ex.awaitTermination(40, TimeUnit.SECONDS);
                }
                if (cancelado) return;
                if (achado[0] == null) { aviso("Não consegui procurar versão nova.\n\nConfira se a box está com internet e se a data e a hora estão certas, e tente de novo."); return; }
                final int atual = a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionCode;
                if (versao[0] <= atual) { aviso("Você já está na versão mais nova (" + atual + ")."); return; }
                ui.post(new Runnable() { public void run() { if (a.isFinishing()) return; espera.dismiss();
                    new AlertDialog.Builder(a).setTitle("Versão nova encontrada").setMessage("Atualizar da versão " + atual + " para a " + versao[0] + "?")
                        .setPositiveButton("Atualizar", new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int w) { instalar(achado[0], atual); }})
                        .setNegativeButton("Agora não", null).show(); }});
            } catch (Exception e) { aviso("Não deu certo: " + e.getClass().getSimpleName()); }
        }}.start();
    }

    @SuppressWarnings("deprecation") void instalar(final String base, final int atual) {
        espera = ProgressDialog.show(a, "Atualizar sistema", "Baixando...", true, false);
        new Thread() { @Override public void run() {
            try {
                byte[] b = baixar(base + "minha-tv.apk", 60000000, 5000);
                final File f = new File(a.getFilesDir(), "atualizacao.apk");
                FileOutputStream o = new FileOutputStream(f); try { o.write(b); } finally { o.close(); }
                PackageInfo p = a.getPackageManager().getPackageArchiveInfo(f.getPath(), 0);
                if (p == null || !p.packageName.equals(a.getPackageName()) || p.versionCode <= atual) { f.delete(); aviso("O arquivo recebido não é uma atualização da Minha TV."); return; }
                f.setReadable(true, false);
                ui.post(new Runnable() { public void run() { if (a.isFinishing()) return; espera.dismiss();
                    try { a.startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(Uri.fromFile(f), "application/vnd.android.package-archive").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
                    catch (Exception e) { aviso("Não consegui abrir o instalador."); } }});
            } catch (Exception e) { aviso("O download falhou. Tente de novo."); }
        }}.start();
    }

    void aviso(final String t) { ui.post(new Runnable() { public void run() { if (a.isFinishing()) return; espera.dismiss();
        new AlertDialog.Builder(a).setTitle("Atualizar sistema").setMessage(t).setPositiveButton("OK", null).show(); }}); }
}
