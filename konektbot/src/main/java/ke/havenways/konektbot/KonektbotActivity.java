package ke.havenways.konektbot;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Message;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.TextView;

/**
 * The chat, full screen: Konektbot's chat page in a WebView. Links that leave the chat
 * (WhatsApp, a phone call, email, a web page) open in the app made for them.
 */
public class KonektbotActivity extends Activity {

    private static final int PICK_FILE = 4711;

    private WebView web;
    private TextView offline;
    private ValueCallback<Uri[]> filePick;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!Konektbot.isReady()) {   // the app was restarted on this screen before init ran
            finish();
            return;
        }
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(getResources().getColor(R.color.konektbot_page));

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);           // keeps the visitor's chat between launches
        s.setSupportMultipleWindows(true);      // window.open → onCreateWindow → the right app
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        web.setBackgroundColor(Color.TRANSPARENT);
        web.setWebViewClient(new ChatClient());
        web.setWebChromeClient(new ChatChrome());
        root.addView(web, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        offline = new TextView(this);
        offline.setText(R.string.konektbot_offline);
        offline.setTextColor(getResources().getColor(R.color.konektbot_ink));
        offline.setTextSize(14);
        offline.setGravity(Gravity.CENTER);
        offline.setVisibility(View.GONE);
        offline.setOnClickListener(v -> {
            offline.setVisibility(View.GONE);
            web.loadUrl(Konektbot.chatUrl(this));
        });
        root.addView(offline, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(root);
        if (state == null || web.restoreState(state) == null) web.loadUrl(Konektbot.chatUrl(this));
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (web != null) web.saveState(out);
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            web.stopLoading();
            web.destroy();
        }
        super.onDestroy();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_FILE || filePick == null) return;
        filePick.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data));
        filePick = null;
    }

    /** Is this the chat page itself (stays here) rather than a link out (opens elsewhere)? */
    private static boolean isChat(Uri uri) {
        String host = Konektbot.host();
        return uri != null && host != null && host.equalsIgnoreCase(uri.getHost())
                && uri.getPath() != null && uri.getPath().startsWith("/chat/");
    }

    private void openOutside(Uri uri) {
        try {
            Intent intent = "intent".equals(uri.getScheme())
                    ? Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME)
                    : new Intent(Intent.ACTION_VIEW, uri);
            intent.addCategory(Intent.CATEGORY_BROWSABLE);
            startActivity(intent);
        } catch (ActivityNotFoundException | java.net.URISyntaxException e) {
            // No app on the phone for this link: the chat carries on.
        }
    }

    private class ChatClient extends WebViewClient {
        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            Uri uri = request.getUrl();
            if (isChat(uri)) return false;
            openOutside(uri);
            return true;
        }

        @SuppressWarnings("deprecation")
        @Override
        public boolean shouldOverrideUrlLoading(WebView view, String url) {   // Android 5–6
            Uri uri = Uri.parse(url);
            if (isChat(uri)) return false;
            openOutside(uri);
            return true;
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            // The chat keeps its visitor in localStorage ({"token": ...}); Live now uses the same one.
            view.evaluateJavascript("(function(){try{return (JSON.parse(localStorage.getItem('hkonekt_chat_"
                    + Konektbot.key() + "')||'{}').token)||''}catch(e){return ''}})()", value -> {
                if (value != null && value.length() > 2) Konektbot.rememberToken(value.replace("\"", ""));
            });
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
            if (request.isForMainFrame()) offline.setVisibility(View.VISIBLE);
        }
    }

    private class ChatChrome extends WebChromeClient {
        /** window.open (WhatsApp, links): catch the address the new window goes to and open it outside. */
        @Override
        public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture, Message resultMsg) {
            final WebView catcher = new WebView(KonektbotActivity.this);
            catcher.setWebViewClient(new WebViewClient() {
                private boolean done;

                private boolean take(Uri uri) {
                    if (done || uri == null || "about".equals(uri.getScheme())) return false;
                    done = true;
                    openOutside(uri);
                    catcher.post(catcher::destroy);
                    return true;
                }

                @Override
                public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest request) {
                    take(request.getUrl());
                    return true;
                }

                @SuppressWarnings("deprecation")
                @Override
                public boolean shouldOverrideUrlLoading(WebView v, String url) {
                    take(Uri.parse(url));
                    return true;
                }

                @Override
                public void onPageStarted(WebView v, String url, android.graphics.Bitmap favicon) {
                    if (url != null && take(Uri.parse(url))) v.stopLoading();
                }
            });
            WebView.WebViewTransport transport = (WebView.WebViewTransport) resultMsg.obj;
            transport.setWebView(catcher);
            resultMsg.sendToTarget();
            return true;
        }

        /** Photo/file upload from the chat. */
        @Override
        public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
            if (filePick != null) filePick.onReceiveValue(null);
            filePick = callback;
            try {
                startActivityForResult(params.createIntent(), PICK_FILE);
            } catch (ActivityNotFoundException e) {
                filePick = null;
                return false;
            }
            return true;
        }
    }
}
