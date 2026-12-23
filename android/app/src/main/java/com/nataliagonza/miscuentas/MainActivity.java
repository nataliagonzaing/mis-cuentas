package com.nataliagonza.miscuentas;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.AtomicFile;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** Muestra la app (los archivos web van adentro del APK) y la conecta con Android. */
public class MainActivity extends Activity {
    private static final String SITIO = "appassets.androidplatform.net"; // dirección interna, no sale a internet
    private static final int ARCHIVO = 1, PERMISO = 2;
    private WebView web;
    private ValueCallback<Uri[]> eleccion;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(false); // no muestra importes en "Recientes"
        if ((getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0) WebView.setWebContentsDebuggingEnabled(true);
        web = new WebView(this);
        web.setBackgroundColor(0xFF050F11);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setTextZoom(100);
        web.addJavascriptInterface(new Puente(), "Nativo");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest p) {
                return archivo(p.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest p) {
                return !SITIO.equals(p.getUrl().getHost());
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> r, FileChooserParams p) {
                if (eleccion != null) eleccion.onReceiveValue(null);
                eleccion = r;
                String[] tipos = p.getAcceptTypes();
                boolean imagen = tipos.length > 0 && tipos[0].startsWith("image");
                try {
                    startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT)
                            .addCategory(Intent.CATEGORY_OPENABLE).setType(imagen ? "image/*" : "*/*"), ARCHIVO);
                } catch (ActivityNotFoundException e) {
                    eleccion = null;
                    return false;
                }
                return true;
            }
        });
        setContentView(web);
        web.loadUrl("https://" + SITIO + "/index.html");
    }

    private WebResourceResponse archivo(Uri u) {
        String ruta = u.getPath();
        if (SITIO.equals(u.getHost()) && ruta != null && !ruta.contains("..")) {
            String tipo = ruta.endsWith(".html") ? "text/html" : ruta.endsWith(".css") ? "text/css"
                    : ruta.endsWith(".png") ? "image/png" : "application/json";
            try {
                return new WebResourceResponse(tipo, tipo.equals("image/png") ? null : "utf-8", getAssets().open("www" + ruta));
            } catch (IOException e) {
                android.util.Log.w("MisCuentas", "No está " + ruta);
            }
        }
        return new WebResourceResponse("text/plain", "utf-8", 404, "No encontrado", null, new ByteArrayInputStream(new byte[0]));
    }

    @Override
    protected void onActivityResult(int pedido, int resultado, Intent datos) {
        super.onActivityResult(pedido, resultado, datos);
        if (pedido != ARCHIVO || eleccion == null) return;
        eleccion.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultado, datos));
        eleccion = null;
    }

    @Override
    public void onRequestPermissionsResult(int pedido, String[] permisos, int[] r) {
        super.onRequestPermissionsResult(pedido, permisos, r);
        if (pedido == PERMISO) responder(r.length > 0 && r[0] == PackageManager.PERMISSION_GRANTED);
    }

    private void responder(boolean si) {
        web.evaluateJavascript("permisoAvisos(" + si + ")", null);
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("atras()", r -> { if (!"true".equals(r)) moveTaskToBack(true); });
    }

    @Override
    protected void onPause() { super.onPause(); web.onPause(); }

    @Override
    protected void onResume() { super.onResume(); web.onResume(); }

    @Override
    protected void onDestroy() { web.destroy(); super.onDestroy(); }

    /** Lo que la página puede pedirle a Android */
    private class Puente {
        private final AtomicFile datos = new AtomicFile(new File(getFilesDir(), "datos.json"));

        @JavascriptInterface
        public synchronized String leer() {
            try {
                return new String(datos.readFully(), StandardCharsets.UTF_8);
            } catch (IOException e) {
                return null; // todavía no hay nada guardado
            }
        }

        @JavascriptInterface
        public synchronized boolean guardar(String texto) {
            FileOutputStream f = null;
            try {
                f = datos.startWrite();
                f.write(texto.getBytes(StandardCharsets.UTF_8));
                datos.finishWrite(f);
                return true;
            } catch (IOException e) {
                if (f != null) datos.failWrite(f);
                return false;
            }
        }

        @JavascriptInterface
        public synchronized void borrar() {
            datos.delete();
            Avisos.programar(MainActivity.this, "[]");
        }

        @JavascriptInterface
        public boolean guardarCopia(String nombre, String texto) {
            ContentValues v = new ContentValues();
            v.put(MediaStore.Downloads.DISPLAY_NAME, nombre.replaceAll("[^a-z0-9.-]", ""));
            v.put(MediaStore.Downloads.MIME_TYPE, "application/json");
            Uri u = null;
            try {
                u = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                if (u == null) return false;
                try (OutputStream o = getContentResolver().openOutputStream(u)) {
                    if (o == null) return false;
                    o.write(texto.getBytes(StandardCharsets.UTF_8));
                }
                return true;
            } catch (IOException | RuntimeException e) {
                if (u != null) getContentResolver().delete(u, null, null);
                return false;
            }
        }

        @JavascriptInterface
        public void programar(String lista) { Avisos.programar(MainActivity.this, lista); }

        @JavascriptInterface
        public void pedirAvisos() {
            runOnUiThread(() -> {
                if (Build.VERSION.SDK_INT >= 33
                        && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                    requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, PERMISO);
                else responder(true);
            });
        }

        @JavascriptInterface
        public void tema(boolean claro) {
            runOnUiThread(() -> {
                int color = claro ? 0xFFEDF2F0 : 0xFF050F11;
                getWindow().setStatusBarColor(color);
                getWindow().setNavigationBarColor(color);
                web.setBackgroundColor(color);
                getWindow().getDecorView().setSystemUiVisibility(claro
                        ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0);
            });
        }

        @JavascriptInterface
        public String version() {
            try {
                return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            } catch (PackageManager.NameNotFoundException e) {
                return "";
            }
        }

        @JavascriptInterface
        public void versiones() {
            runOnUiThread(() -> {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW,
                            Uri.parse("https://github.com/nataliagonzaing/mis-cuentas/releases/latest")));
                } catch (ActivityNotFoundException e) {
                    android.util.Log.w("MisCuentas", "No hay navegador");
                }
            });
        }
    }
}
