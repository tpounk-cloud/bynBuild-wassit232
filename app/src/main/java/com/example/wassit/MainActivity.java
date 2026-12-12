package com.example.wassit;

import android.app.Activity;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final String URL = "https://wassitonline.anem.dz";
    private WebView web;
    private ProgressBar bar;
    private LinearLayout root, top;
    private TextView toggle;
    private SharedPreferences prefs;
    private boolean dark;

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("p", MODE_PRIVATE);
        boolean sys = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        dark = prefs.getBoolean("dark", sys);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(16), dp(10), dp(12), dp(10));

        TextView title = new TextView(this);
        title.setText("Wassit");
        title.setTextColor(Color.WHITE);
        title.setTextSize(19);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        top.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));

        toggle = new TextView(this);
        toggle.setTextSize(22);
        toggle.setPadding(dp(10), dp(2), dp(10), dp(2));
        toggle.setOnClickListener(v -> {
            dark = !dark;
            prefs.edit().putBoolean("dark", dark).apply();
            applyTheme();
        });
        top.addView(toggle, new LinearLayout.LayoutParams(-2, -2));

        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));

        web = new WebView(this);
        root.addView(top, new LinearLayout.LayoutParams(-1, -2));
        root.addView(bar, new LinearLayout.LayoutParams(-1, dp(3)));
        root.addView(web, new LinearLayout.LayoutParams(-1, 0, 1f));
        setContentView(root);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(web, true);

        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageStarted(WebView v, String u, Bitmap f) { bar.setVisibility(View.VISIBLE); }
            @Override public void onPageFinished(WebView v, String u) {
                bar.setVisibility(View.GONE);
                cm.flush();
                invertFallback();
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView v, int p) { bar.setProgress(p); }
        });

        applyTheme();
        if (b == null) web.loadUrl(URL); else web.restoreState(b);
    }

    private void applyTheme() {
        int topColor = dark ? 0xFF0B1F3A : 0xFF1565C0;
        int bg = dark ? 0xFF0F0F14 : Color.WHITE;
        top.setBackgroundColor(topColor);
        root.setBackgroundColor(bg);
        web.setBackgroundColor(bg);
        getWindow().setStatusBarColor(topColor);
        getWindow().setNavigationBarColor(bg);
        toggle.setText(dark ? "☀️" : "🌙");

        WebSettings s = web.getSettings();
        if (Build.VERSION.SDK_INT >= 33) {
            s.setAlgorithmicDarkeningAllowed(dark);
        } else if (Build.VERSION.SDK_INT >= 29) {
            s.setForceDark(dark ? WebSettings.FORCE_DARK_ON : WebSettings.FORCE_DARK_OFF);
        }
        invertFallback();
    }

    // Android 7-9 have no native dark support for WebView: invert colors with CSS.
    private void invertFallback() {
        if (Build.VERSION.SDK_INT >= 29) return;
        String js = "(function(){var id='__dk',e=document.getElementById(id);"
                + "if(" + dark + "){if(!e){e=document.createElement('style');e.id=id;"
                + "e.textContent='html{filter:invert(1) hue-rotate(180deg)}img,video{filter:invert(1) hue-rotate(180deg)}';"
                + "document.documentElement.appendChild(e);}}else if(e){e.remove();}})();";
        web.evaluateJavascript(js, null);
    }

    @Override protected void onSaveInstanceState(Bundle o) { super.onSaveInstanceState(o); web.saveState(o); }

    @Override public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
}
