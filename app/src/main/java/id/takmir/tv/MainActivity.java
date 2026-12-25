package id.takmir.tv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;

/**
 * TV Masjid Al-Uswah: membuka halaman TV Display (Apps Script) layar penuh.
 * - Suara otomatis: tidak perlu menyentuh layar (setMediaPlaybackRequiresUserGesture(false)).
 * - Offline: halaman menyimpan salinan dirinya (jadwal, pengaturan, audio) ke penyimpanan aplikasi;
 *   bila internet mati atau server tak terjangkau, salinan itu dibuka otomatis.
 */
public class MainActivity extends Activity {

    private static final long JEDA_ULANG_MS = 120000L;   // coba online lagi tiap 2 menit saat memakai salinan
    private static final long BATAS_KELUAR_MS = 2000L;   // tekan Kembali dua kali untuk keluar
    private static final long BATAS_SNAPSHOT = 200L * 1048576L;

    private WebView web;
    private SharedPreferences pref;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private String mode = "";            // "online" | "salinan" | "pesan"
    private long terakhirBack = 0;
    private volatile String perintah = "";
    private FileOutputStream sedangMenulis = null;
    private AlertDialog dialog = null;

    private final Runnable ulangOnline = new Runnable() {
        @Override public void run() {
            if (!"online".equals(mode) && online()) { muatOnline(); }
            ui.postDelayed(this, JEDA_ULANG_MS);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        pref = getSharedPreferences("tv", MODE_PRIVATE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        web = new WebView(this);
        web.setBackgroundColor(0xFF0A3328);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);   // suara/video langsung berjalan tanpa sentuhan
        s.setAllowFileAccess(true);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(web, true);

        web.addJavascriptInterface(new Jembatan(), "AndroidTV");
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView v, String u) {
                super.onPageFinished(v, u);
                String h = Uri.parse(u == null ? "" : u).getHost();
                if (h != null && h.endsWith("google.com")) v.evaluateJavascript(SKRIP_SPANDUK, null);   // web app /exec langsung
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r != null && r.isForMainFrame() && "online".equals(mode)) { bukaSalinanAtauPesan(); }
            }
            @Override public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) {
                ui.post(new Runnable() { @Override public void run() { recreate(); } });
                return true;
            }
        });

        if (online()) muatOnline(); else bukaSalinanAtauPesan();
        ui.postDelayed(ulangOnline, JEDA_ULANG_MS);
    }

    /** Menyembunyikan spanduk bawaan Apps Script ("dibuat oleh pengguna Google Apps Script") di halaman /exec. */
    private static final String SKRIP_SPANDUK =
        "(function(){if(window.__sp)return;window.__sp=1;"
        + "var re=/(dibuat oleh pengguna|created by another|bukan oleh Google|not by Google)/i;"
        + "function cari(){var n=document.body?document.body.getElementsByTagName('*'):[];"
        + "for(var i=0;i<n.length;i++){var e=n[i],t=e.tagName;"
        + "if(t==='IFRAME'||t==='SCRIPT'||t==='STYLE'||e.getAttribute('data-sp'))continue;"
        + "if(e.children.length>4||e.querySelector('iframe'))continue;"
        + "var x=e.textContent||'';"
        + "if(x.length<400&&re.test(x)){var w=e;"
        + "while(w.parentElement&&w.parentElement!==document.body&&!w.parentElement.querySelector('iframe')&&(w.parentElement.textContent||'').length<500)w=w.parentElement;"
        + "w.setAttribute('data-sp','1');w.style.setProperty('display','none','important');}}}"
        + "cari();try{new MutationObserver(cari).observe(document.documentElement,{childList:true,subtree:true});}catch(e){}"
        + "setTimeout(cari,800);setTimeout(cari,2500);})();";

    // ---------- Pemuatan ----------
    private String alamat() { return pref.getString("url", getString(R.string.url_tv)); }
    private File berkasSalinan() { return new File(getFilesDir(), "tv-offline.html"); }

    private void muatOnline() { mode = "online"; web.loadUrl(alamat()); }

    private void bukaSalinanAtauPesan() {
        File f = berkasSalinan();
        if (f.exists() && f.length() > 0) {
            mode = "salinan";
            web.loadUrl("file://" + f.getAbsolutePath());
        } else {
            mode = "pesan";
            web.loadDataWithBaseURL(null,
                "<html><body style='margin:0;background:#0A3328;color:#fff;font-family:sans-serif;display:flex;align-items:center;justify-content:center;height:100vh;text-align:center'>"
                + "<div><div style='font-size:5vh;color:#e8be54'>TV Masjid Al-Uswah</div>"
                + "<div style='font-size:3.2vh;margin-top:2vh'>Tidak ada koneksi internet dan belum ada salinan offline.</div>"
                + "<div style='font-size:2.6vh;margin-top:2vh;opacity:.85'>Sambungkan TV ke internet. Salinan offline dibuat otomatis beberapa menit setelah TV tampil.</div></div></body></html>",
                "text/html", "utf-8", null);
        }
    }

    private boolean online() {
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkInfo n = cm.getActiveNetworkInfo();
            return n != null && n.isConnected();
        } catch (Exception e) { return true; }
    }

    // ---------- Tombol ----------
    @Override public boolean dispatchKeyEvent(KeyEvent ev) {
        int k = ev.getKeyCode();
        if (k == KeyEvent.KEYCODE_MENU || k == KeyEvent.KEYCODE_SETTINGS || k == KeyEvent.KEYCODE_INFO) {
            if (ev.getAction() == KeyEvent.ACTION_DOWN && ev.getRepeatCount() == 0) tampilMenu();
            return true;
        }
        // Tahan tombol OK/tengah ± 1,5 detik membuka menu (tekan biasa tetap diteruskan ke halaman)
        if ((k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER)
                && ev.getAction() == KeyEvent.ACTION_DOWN && ev.getRepeatCount() == 6) {
            tampilMenu();
            return true;
        }
        return super.dispatchKeyEvent(ev);
    }

    @Override public void onBackPressed() {
        long t = System.currentTimeMillis();
        if (t - terakhirBack < BATAS_KELUAR_MS) { finish(); return; }
        terakhirBack = t;
        Toast.makeText(this, "Tekan Kembali sekali lagi untuk keluar", Toast.LENGTH_SHORT).show();
    }

    // ---------- Menu ----------
    private void tampilMenu() {
        if (dialog != null && dialog.isShowing()) return;
        final String[] item = { "Muat ulang", "Buat salinan offline sekarang", "Ganti alamat TV", "Info", "Keluar" };
        dialog = new AlertDialog.Builder(this).setTitle("TV Masjid Al-Uswah")
            .setItems(item, new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int i) {
                    if (i == 0) { if (online()) muatOnline(); else bukaSalinanAtauPesan(); }
                    else if (i == 1) { perintah = "snapshot"; Toast.makeText(MainActivity.this, online() ? "Salinan offline dibuat..." : "Perlu internet untuk membuat salinan", Toast.LENGTH_LONG).show(); if (!"online".equals(mode) && online()) muatOnline(); }
                    else if (i == 2) tanyaAlamat();
                    else if (i == 3) tampilInfo();
                    else finish();
                }
            }).setNegativeButton("Tutup", null).create();
        dialog.show();
    }

    private void tanyaAlamat() {
        final EditText et = new EditText(this);
        et.setText(alamat());
        et.setSingleLine(true);
        new AlertDialog.Builder(this).setTitle("Alamat TV Display").setView(et)
            .setPositiveButton("Simpan", new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) {
                    String u = et.getText().toString().trim();
                    if (u.startsWith("https://")) { pref.edit().putString("url", u).apply(); if (online()) muatOnline(); }
                    else Toast.makeText(MainActivity.this, "Alamat harus diawali https://", Toast.LENGTH_LONG).show();
                }
            })
            .setNeutralButton("Bawaan", new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) { pref.edit().remove("url").apply(); if (online()) muatOnline(); }
            })
            .setNegativeButton("Batal", null).show();
    }

    private void tampilInfo() {
        String v = "-";
        try { v = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception ignore) { }
        long jam = umurJam();
        String s = "Versi aplikasi: " + v + "\nMode saat ini: " + ("online".equals(mode) ? "Online" : "salinan".equals(mode) ? "Salinan offline" : "Menunggu internet")
            + "\nSalinan offline: " + (jam < 0 ? "belum ada" : (jam == 0 ? "kurang dari 1 jam lalu" : jam + " jam lalu"))
            + "\n\nAlamat:\n" + alamat();
        new AlertDialog.Builder(this).setTitle("Info").setMessage(s).setPositiveButton("OK", null).show();
    }

    private long umurJam() {
        long t = pref.getLong("snapWaktu", 0);
        if (t <= 0 || !berkasSalinan().exists()) return -1;
        return Math.max(0, (System.currentTimeMillis() - t) / 3600000L);
    }

    // ---------- Layar penuh ----------
    @Override public void onWindowFocusChanged(boolean f) {
        super.onWindowFocusChanged(f);
        if (f) {
            getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
    }

    @Override protected void onResume() { super.onResume(); if (web != null) web.onResume(); }
    @Override protected void onPause() { if (web != null) web.onPause(); super.onPause(); }
    @Override protected void onDestroy() {
        ui.removeCallbacksAndMessages(null);
        try { if (sedangMenulis != null) sedangMenulis.close(); } catch (Exception ignore) { }
        if (web != null) { web.destroy(); web = null; }
        super.onDestroy();
    }

    // ---------- Jembatan JavaScript (dipanggil dari halaman TV) ----------
    private class Jembatan {
        private long ditulis = 0;

        @JavascriptInterface public synchronized void simpanSnapshotMulai() {
            try {
                if (sedangMenulis != null) { try { sedangMenulis.close(); } catch (Exception ignore) { } }
                File tmp = new File(getFilesDir(), "tv-offline.tmp");
                sedangMenulis = new FileOutputStream(tmp, false);
                ditulis = 0;
            } catch (Exception e) { sedangMenulis = null; }
        }

        @JavascriptInterface public synchronized void simpanSnapshotBagian(String b64) {
            if (sedangMenulis == null) return;
            try {
                byte[] d = Base64.decode(b64, Base64.DEFAULT);
                ditulis += d.length;
                if (ditulis > BATAS_SNAPSHOT) { sedangMenulis.close(); sedangMenulis = null; return; }
                sedangMenulis.write(d);
            } catch (Exception e) { try { sedangMenulis.close(); } catch (Exception ignore) { } sedangMenulis = null; }
        }

        @JavascriptInterface public synchronized boolean simpanSnapshotSelesai() {
            if (sedangMenulis == null) return false;
            try {
                sedangMenulis.flush(); sedangMenulis.close(); sedangMenulis = null;
                File tmp = new File(getFilesDir(), "tv-offline.tmp");
                File tujuan = berkasSalinan();
                if (tujuan.exists()) tujuan.delete();
                boolean ok = tmp.renameTo(tujuan);
                if (ok) pref.edit().putLong("snapWaktu", System.currentTimeMillis()).apply();
                return ok;
            } catch (Exception e) { sedangMenulis = null; return false; }
        }

        @JavascriptInterface public int umurSnapshotJam() { return (int) umurJam(); }

        @JavascriptInterface public String ambilPerintah() { String p = perintah; perintah = ""; return p; }

        @JavascriptInterface public String versi() {
            try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception e) { return ""; }
        }
    }
}
