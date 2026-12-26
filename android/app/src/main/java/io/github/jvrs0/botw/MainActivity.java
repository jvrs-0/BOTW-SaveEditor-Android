package io.github.jvrs0.botw;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.webkit.*;
import android.widget.Toast;
import java.io.OutputStream;

public class MainActivity extends Activity {
    private WebView web;
    private static final int OPEN = 1, SAVE = 2;
    private ValueCallback<Uri[]> picker;
    private byte[] pending;
    private Uri source;                 // file yang dibuka, untuk ditimpa langsung
    private volatile boolean backedUp;  // timpa hanya jika salinan backup berhasil

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        web.setFitsSystemWindows(true);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(true);
        web.addJavascriptInterface(this, "AndroidSave");
        // Link luar dibuka di browser, supaya editor (dan editan) tidak tergantikan
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest request) {
                Uri url = request.getUrl();
                if ("file".equals(url.getScheme())) return false;
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, url));
                } catch (android.content.ActivityNotFoundException e) {
                    Toast.makeText(MainActivity.this, "Tidak ada browser", Toast.LENGTH_SHORT).show();
                }
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (picker != null) picker.onReceiveValue(null);
                picker = cb;
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("*/*");
                startActivityForResult(i, OPEN);
                return true;
            }
        });
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("(function(){var e=document.getElementById('the-editor');return !!e&&e.offsetParent!==null})()", open -> {
            if (!"true".equals(open)) { finish(); return; }
            new android.app.AlertDialog.Builder(this)
                .setMessage("Keluar? Perubahan yang belum disimpan akan hilang.")
                .setPositiveButton("Keluar", (d, w) -> finish())
                .setNegativeButton("Batal", null)
                .show();
        });
    }

    // Salinan file asli ke Download/BOTW-Backup (Android 10+), selain itu ke folder app
    @JavascriptInterface
    public void backup(String name, String data) {
        String file = System.currentTimeMillis() + "-" + name.replaceAll("[\\\\/:]", "_");
        byte[] bytes = Base64.decode(data, Base64.DEFAULT);
        keepCopy(file, bytes);
        try {
            OutputStream out;
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                android.content.ContentValues v = new android.content.ContentValues();
                v.put("_display_name", file);
                v.put("relative_path", "Download/BOTW-Backup");
                out = getContentResolver().openOutputStream(getContentResolver().insert(
                    android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, v));
            } else {
                out = new java.io.FileOutputStream(new java.io.File(getExternalFilesDir(null), file));
            }
            try (OutputStream o = out) { o.write(bytes); }
        } catch (Exception e) {
            runOnUiThread(() -> Toast.makeText(this, "Backup gagal: " + e.getMessage(), Toast.LENGTH_LONG).show());
        }
    }

    // Salinan internal (20 terbaru) untuk menu Pulihkan backup
    private java.io.File backupDir() {
        java.io.File dir = new java.io.File(getFilesDir(), "backups");
        dir.mkdirs();
        return dir;
    }

    private java.io.File[] backups() {
        java.io.File[] files = backupDir().listFiles();
        if (files == null) return new java.io.File[0];
        // nama diawali waktu, jadi urut terbalik = terbaru dulu
        java.util.Arrays.sort(files, java.util.Collections.reverseOrder());
        return files;
    }

    private void keepCopy(String file, byte[] bytes) {
        try (OutputStream o = new java.io.FileOutputStream(new java.io.File(backupDir(), file))) {
            o.write(bytes);
        } catch (Exception e) {
            android.util.Log.w("BOTW", "Salinan backup gagal", e);
            return;
        }
        backedUp = true;
        java.io.File[] all = backups();
        for (int i = 20; i < all.length; i++) all[i].delete();
    }

    @JavascriptInterface
    public String listBackups() {
        org.json.JSONArray list = new org.json.JSONArray();
        for (java.io.File f : backups()) {
            String[] part = f.getName().split("-", 2);
            if (part.length < 2) continue;
            try {
                list.put(new org.json.JSONObject().put("file", f.getName())
                    .put("time", Long.parseLong(part[0])).put("name", part[1]));
            } catch (Exception e) {
                android.util.Log.w("BOTW", "Backup dilewati", e);
            }
        }
        return list.toString();
    }

    @JavascriptInterface
    public void restore(String file) {
        for (java.io.File f : backups()) {
            if (!f.getName().equals(file)) continue;
            try {
                byte[] bytes = java.nio.file.Files.readAllBytes(f.toPath());
                saveAs(file.substring(file.indexOf('-') + 1), Base64.encodeToString(bytes, Base64.DEFAULT));
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, "Gagal membaca backup", Toast.LENGTH_LONG).show());
            }
        }
    }

    @JavascriptInterface
    public void save(String name, String data) {
        runOnUiThread(() -> {
            if (source == null || !backedUp) { saveAs(name, data); return; }
            new android.app.AlertDialog.Builder(this)
                .setTitle("Simpan ke mana?")
                .setPositiveButton("Timpa file asli", (d, w) -> overwrite(name, data))
                .setNegativeButton("Simpan sebagai", (d, w) -> saveAs(name, data))
                .setNeutralButton("Batal", null)
                .show();
        });
    }

    private void overwrite(String name, String data) {
        try (OutputStream out = getContentResolver().openOutputStream(source, "wt")) {
            out.write(Base64.decode(data, Base64.DEFAULT));
            Toast.makeText(this, "File asli diperbarui", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Tidak bisa menimpa, pilih lokasi lain", Toast.LENGTH_LONG).show();
            saveAs(name, data);
        }
    }

    private void saveAs(String name, String data) {
        pending = Base64.decode(data, Base64.DEFAULT);
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/octet-stream");
        i.putExtra(Intent.EXTRA_TITLE, name);
        startActivityForResult(i, SAVE);
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        Uri uri = (result == RESULT_OK && data != null) ? data.getData() : null;
        if (request == OPEN && picker != null) {
            if (uri != null) { source = uri; backedUp = false; }
            picker.onReceiveValue(uri == null ? null : new Uri[]{uri});
            picker = null;
        } else if (request == SAVE && uri != null && pending != null) {
            try (OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
                out.write(pending);
                Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "Save failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }
    }
}
