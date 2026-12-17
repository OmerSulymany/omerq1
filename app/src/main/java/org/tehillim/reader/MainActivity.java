package org.tehillim.reader;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Insets;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private FrameLayout root;
    private WebView view;
    private boolean recoveredOnce;
    private boolean destroying;
    private static final String TAG = "Tehillim";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(11, 24, 36));
        setContentView(root);
        configureWindow();
        startReader();
    }

    private void configureWindow() {
        Window window = getWindow();
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false);
            window.setStatusBarColor(Color.TRANSPARENT);
            window.setNavigationBarColor(Color.TRANSPARENT);
            WindowInsetsController controller = window.getInsetsController();
            if (controller != null) {
                controller.setSystemBarsAppearance(0,
                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS |
                    WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
            }
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                Insets safe = insets.getInsetsIgnoringVisibility(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                Insets ime = insets.getInsets(WindowInsets.Type.ime());
                v.setPadding(safe.left, safe.top, safe.right, Math.max(safe.bottom, ime.bottom));
                return WindowInsets.CONSUMED;
            });
            root.post(root::requestApplyInsets);
        }
    }

    private void startReader() {
        if (destroying || isFinishing()) return;
        try {
            view = new WebView(this);
            WebSettings s = view.getSettings();
            s.setJavaScriptEnabled(true);
            s.setDomStorageEnabled(true);
            s.setAllowFileAccess(false);
            s.setAllowContentAccess(false);
            s.setAllowFileAccessFromFileURLs(false);
            s.setAllowUniversalAccessFromFileURLs(false);
            s.setBlockNetworkLoads(true);
            s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
            view.setWebChromeClient(new WebChromeClient());
            view.setWebViewClient(new WebViewClient() {
                @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return true; }
                @Override public boolean shouldOverrideUrlLoading(WebView v, String u) { return true; }
                @Override public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail detail) {
                    Log.e(TAG, "WebView renderer stopped; recovering");
                    if (view == v) view = null;
                    root.removeView(v);
                    v.destroy();
                    if (!destroying) {
                        if (!recoveredOnce) {
                            recoveredOnce = true;
                            root.post(() -> startReader());
                        } else showRecovery();
                    }
                    return true;
                }
            });
            root.removeAllViews();
            root.addView(view, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            view.loadUrl("file:///android_asset/index.html");
        } catch (RuntimeException e) {
            Log.e(TAG, "Reader initialization failed", e);
            disposeReader();
            showRecovery();
        }
    }

    private void showRecovery() {
        if (destroying) return;
        root.removeAllViews();
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setPadding(32, 32, 32, 32);
        panel.setBackgroundColor(Color.rgb(245,241,233));
        TextView msg = new TextView(this);
        msg.setText("לא ניתן לפתוח את התהילים כרגע. אפשר לנסות שוב או לעדכן את Android System WebView.");
        msg.setTextSize(18);
        msg.setTextColor(Color.rgb(41,42,38));
        msg.setGravity(Gravity.CENTER);
        panel.addView(msg);
        Button retry = new Button(this);
        retry.setText("נסה שוב");
        retry.setOnClickListener(v -> { recoveredOnce = false; startReader(); });
        panel.addView(retry);
        root.addView(panel, new FrameLayout.LayoutParams(-1,-1));
    }

    private void disposeReader() {
        WebView old = view;
        view = null;
        if (old != null) {
            root.removeView(old);
            old.destroy();
        }
    }

    @Override public void onBackPressed() {
        if (view == null) { finish(); return; }
        view.evaluateJavascript("window.appBack && window.appBack()", result -> {
            if (!"true".equals(result) && !destroying) finish();
        });
    }

    @Override protected void onDestroy() {
        destroying = true;
        disposeReader();
        super.onDestroy();
    }
}
