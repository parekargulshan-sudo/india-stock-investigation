package com.indiastock.investigation;
import android.app.Activity;
import android.os.Bundle;
import android.webkit.*;
import android.widget.*;
import android.view.*;
import com.chaquo.python.*;
import com.chaquo.python.android.AndroidPlatform;
import java.io.*;
import java.net.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class MainActivity extends Activity {
    static final AtomicBoolean started = new AtomicBoolean(false);
    static final AtomicBoolean preparing = new AtomicBoolean(false);
    WebView web;
    int pageZoom = 100;
    void applyZoom(int value) {
        pageZoom = Math.max(50, Math.min(200, value));
        web.evaluateJavascript("document.documentElement.style.zoom = "+(pageZoom / 100.0)+";", null);
    }
    TextView status;
    final String url = "http://127.0.0.1:8080/";
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(1);
        layout.setPadding(0, getResources().getDimensionPixelSize(getResources().getIdentifier("status_bar_height","dimen","android")),0,0);
        status = new TextView(this); status.setText("Starting local market engine…"); layout.addView(status);
        LinearLayout buttons = new LinearLayout(this);
        Button refresh = new Button(this); refresh.setText("Dashboard"); buttons.addView(refresh);
        layout.addView(buttons);
        LinearLayout zoom = new LinearLayout(this);
        for (String label : new String[]{"−", "100%", "+"}) {
            Button bZoom = new Button(this); bZoom.setText(label);
            zoom.addView(bZoom, new LinearLayout.LayoutParams(0,-2,1));
            bZoom.setOnClickListener(v -> applyZoom(label.equals("−") ? pageZoom-10 : label.equals("+") ? pageZoom+10 : 100));
        }
        layout.addView(zoom);
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setSupportZoom(true);
        web.getSettings().setBuiltInZoomControls(true);
        web.getSettings().setDisplayZoomControls(false);
        web.getSettings().setUseWideViewPort(true);
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) { super.onPageFinished(view,url); applyZoom(pageZoom); }
        });
        layout.addView(web,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(layout);
        refresh.setOnClickListener(v -> waitForServer());
        if (started.compareAndSet(false,true)) new Thread(() -> {
            try {
                if (!Python.isStarted()) Python.start(new AndroidPlatform(getApplicationContext()));
                File zip = new File(getFilesDir(),"marketlab.zip");
                try(InputStream in=getAssets().open("marketlab.zip"); OutputStream out=new FileOutputStream(zip)) { byte[] buf=new byte[8192]; int n; while((n=in.read(buf))!=-1) out.write(buf,0,n); }
                PyObject entry=Python.getInstance().getModule("mobile_entry");
                entry.callAttr("prepare",getFilesDir().getAbsolutePath(),zip.getAbsolutePath());
                entry.callAttr("serve");
            } catch(Exception e) { started.set(false); message("Engine failed: "+e.getMessage()); }
        }).start();
        waitForServer();
    }
    void message(String s) { runOnUiThread(() -> status.setText(s)); }
    void waitForServer() {
        new Thread(() -> {
            for(int i=0;i<120;i++) {
                try { HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection(); c.setConnectTimeout(1000); c.setReadTimeout(1000); int code=c.getResponseCode(); c.disconnect(); if(code==200) { runOnUiThread(() -> {status.setText("Local engine connected"); web.loadUrl(url);}); return; } } catch(Exception ignored) {}
                try {Thread.sleep(1000);} catch(InterruptedException e){return;}
            }
            message("Engine not ready. Tap Dashboard to retry.");
        }).start();
    }
}
