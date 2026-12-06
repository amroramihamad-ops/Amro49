package com.amro.amro49;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String PREFS = "amro49";
    private static final String SERVER = "server";
    private EditText serverInput;
    private EditText targetInput;
    private EditText questionInput;
    private TextView status;
    private TextView result;
    private Button runButton;
    private ProgressBar progress;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        buildNativeScreen();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private TextView label(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(14);
        view.setTextColor(Color.DKGRAY);
        view.setPadding(0, dp(14), 0, dp(4));
        return view;
    }

    private EditText input(String hint) {
        EditText view = new EditText(this);
        view.setHint(hint);
        view.setTextSize(16);
        view.setSingleLine(false);
        view.setPadding(dp(12), dp(8), dp(12), dp(8));
        return view;
    }

    private void buildNativeScreen() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(28), dp(20), dp(32));
        root.setBackgroundColor(Color.WHITE);
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("Amro49");
        title.setTextSize(28);
        title.setTextColor(Color.rgb(31, 35, 41));
        title.setGravity(Gravity.START);
        root.addView(title, new LinearLayout.LayoutParams(-1, -2));

        TextView subtitle = new TextView(this);
        subtitle.setText("تطبيق Native لتحليل البيانات العامة عبر Osintgram");
        subtitle.setTextSize(15);
        subtitle.setTextColor(Color.GRAY);
        root.addView(subtitle, new LinearLayout.LayoutParams(-1, -2));

        root.addView(label("رابط خادم Osintgram HTTPS"));
        serverInput = input("https://osint.example.com");
        serverInput.setSingleLine(true);
        serverInput.setText(prefs.getString(SERVER, ""));
        root.addView(serverInput, new LinearLayout.LayoutParams(-1, -2));

        root.addView(label("اسم الحساب العام (اختياري للهاشتاغ/المكان)"));
        targetInput = input("username");
        targetInput.setSingleLine(true);
        root.addView(targetInput, new LinearLayout.LayoutParams(-1, -2));

        root.addView(label("ماذا تريد أن تعرف؟"));
        questionInput = input("مثال: كم عدد المتابعين وما أكثر الوسوم استخدامًا؟");
        questionInput.setMinLines(3);
        questionInput.setGravity(Gravity.TOP | Gravity.START);
        root.addView(questionInput, new LinearLayout.LayoutParams(-1, dp(100)));

        runButton = new Button(this);
        runButton.setText("تنفيذ التحليل");
        runButton.setOnClickListener(v -> runQuery());
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(-1, -2);
        buttonParams.topMargin = dp(16);
        root.addView(runButton, buttonParams);

        progress = new ProgressBar(this);
        progress.setVisibility(View.GONE);
        root.addView(progress, new LinearLayout.LayoutParams(-1, dp(48)));

        status = new TextView(this);
        status.setTextSize(14);
        status.setTextColor(Color.DKGRAY);
        root.addView(status, new LinearLayout.LayoutParams(-1, -2));

        result = new TextView(this);
        result.setTextSize(15);
        result.setTextColor(Color.rgb(31, 35, 41));
        result.setPadding(0, dp(16), 0, 0);
        root.addView(result, new LinearLayout.LayoutParams(-1, -2));
        setContentView(scroll);
    }

    private void runQuery() {
        String server = serverInput.getText().toString().trim().replaceAll("/+$", "");
        String target = targetInput.getText().toString().trim();
        String question = questionInput.getText().toString().trim();
        if (!server.startsWith("https://")) {
            serverInput.setError("استخدم رابط HTTPS");
            return;
        }
        if (question.isEmpty()) {
            questionInput.setError("اكتب سؤال التحليل");
            return;
        }
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(SERVER, server).apply();
        setBusy(true);
        status.setText("جارٍ الاتصال بالخادم وتشغيل التحليل...");
        result.setText("");
        executor.execute(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("message", question);
                if (!target.isEmpty()) body.put("target", target);
                body.put("verbose", false);
                body.put("max_items", 25);
                String response = post(server + "/api/query", body.toString());
                JSONObject json = new JSONObject(response);
                String answer = json.optString("answer", "");
                int calls = json.optInt("api_calls_total", 0);
                JSONArray tools = json.optJSONArray("tool_calls");
                StringBuilder output = new StringBuilder();
                output.append(answer.isEmpty() ? "اكتمل التنفيذ بدون ملخص نصي.\n" : answer);
                output.append("\n\nطلبات البيانات: ").append(calls);
                if (tools != null) output.append("\nالأدوات المنفذة: ").append(tools.length());
                showResult(output.toString(), "اكتمل التحليل");
            } catch (Exception error) {
                showResult("فشل الاتصال أو التنفيذ:\n" + error.getMessage(), "حدث خطأ");
            }
        });
    }

    private String post(String endpoint, String json) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(endpoint).openConnection();
        connection.setRequestMethod("POST");
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(180000);
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        try (OutputStream output = connection.getOutputStream()) { output.write(body); }
        int code = connection.getResponseCode();
        InputStream stream = code >= 400 ? connection.getErrorStream() : connection.getInputStream();
        StringBuilder response = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) response.append(line);
        }
        if (code >= 400) throw new Exception("HTTP " + code + ": " + response);
        return response.toString();
    }

    private void setBusy(boolean busy) {
        runOnUiThread(() -> {
            runButton.setEnabled(!busy);
            progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        });
    }

    private void showResult(String text, String state) {
        runOnUiThread(() -> {
            setBusy(false);
            status.setText(state);
            result.setText(text);
        });
    }

    @Override protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
