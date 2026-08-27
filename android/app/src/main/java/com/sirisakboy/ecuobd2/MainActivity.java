package com.sirisakboy.ecuobd2;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.ViewGroup;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/**
 * ECU OBD2 — WebView wrapper around the bundled web app (assets/public).
 *
 * Note: Android WebView does not expose Web Bluetooth / Web Serial, so in the
 * APK the Simulator mode works fully; live OBD2 (BLE ELM327) / K-line (FTDI)
 * should be used from Chrome on Android, where those APIs are available.
 */
public class MainActivity extends Activity {
    private WebView web;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        web.setBackgroundColor(Color.parseColor("#0b1220"));
        web.setWebViewClient(new WebViewClient());
        web.loadUrl("file:///android_asset/public/index.html");
        setContentView(web, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) {
            web.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
