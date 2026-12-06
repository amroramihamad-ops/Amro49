package com.amro.amro49;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final String PREFS = "amro49";
    private static final String URL = "url";
    private WebView webView;
    private EditText address;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        showLauncher();
    }

    private void showLauncher() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(40, 56, 40, 40);
        root.setBackgroundColor(Color.WHITE);

        TextView title = new TextView(this);
        title.setText("Amro49 / Osintgram");
        title.setTextSize(24);
        title.setTextColor(Color.rgb(30, 30, 30));
        root.addView(title, new LinearLayout.LayoutParams(-1, -2));

        TextView hint = new TextView(this);
        hint.setText("أدخل رابط خادم Osintgram HTTPS");
        hint.setTextSize(16);
        root.addView(hint, new LinearLayout.LayoutParams(-1, -2));

        address = new EditText(this);
        address.setSingleLine(true);
        address.setHint("https://osint.example.com");
        address.setText(prefs.getString(URL, ""));
        root.addView(address, new LinearLayout.LayoutParams(-1, -2));

        Button open = new Button(this);
        open.setText("فتح الخادم");
        open.setOnClickListener(v -> openServer());
        root.addView(open, new LinearLayout.LayoutParams(-1, -2));
        setContentView(root);
    }

    private void openServer() {
        String value = address.getText().toString().trim();
        if (!value.startsWith("https://")) { address.setError("استخدم رابط HTTPS"); return; }
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(URL, value).apply();
        webView = new WebView(this);
        webView.setWebViewClient(new WebViewClient());
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        webView.loadUrl(value);
        setContentView(webView);
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack(); else super.onBackPressed();
    }
}
