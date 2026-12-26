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
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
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
            try (OutputStream o = out) { o.write(Base64.decode(data, Base64.DEFAULT)); }
        } catch (Exception e) {
            runOnUiThread(() -> Toast.makeText(this, "Backup gagal: " + e.getMessage(), Toast.LENGTH_LONG).show());
        }
    }

    @JavascriptInterface
    public void save(String name, String data) {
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
