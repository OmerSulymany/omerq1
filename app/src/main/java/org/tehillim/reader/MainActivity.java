package org.tehillim.reader;
import android.app.Activity; import android.os.Bundle; import android.webkit.*; import android.view.View; import android.view.WindowInsets;
public class MainActivity extends Activity {
 private WebView view;
 @Override public void onCreate(Bundle b) {super.onCreate(b);view=new WebView(this);setContentView(view); if(android.os.Build.VERSION.SDK_INT>=35){view.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets bars=i.getInsets(WindowInsets.Type.systemBars());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);return i;});} WebSettings s=view.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(true);s.setAllowContentAccess(false);s.setAllowFileAccessFromFileURLs(false);s.setAllowUniversalAccessFromFileURLs(false);s.setBlockNetworkLoads(true);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);view.setWebChromeClient(new WebChromeClient());view.setWebViewClient(new WebViewClient(){@Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}@Override public boolean shouldOverrideUrlLoading(WebView v,String u){return true;}});view.loadUrl("file:///android_asset/index.html");}
 @Override public void onBackPressed(){view.evaluateJavascript("window.appBack && window.appBack()",r->{if(!"true".equals(r))finish();});}
}
