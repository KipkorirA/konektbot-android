package ke.havenways.konektbot;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.Charset;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * "Live now" in Konektbot: while the app is open, the screen someone is on is sent every
 * 30 seconds (app://&lt;package&gt;/&lt;screen&gt;), like the website bubble does for pages.
 * The same visitor token opens their chat, so a "hi" from the live board lands there.
 */
final class Presence implements Application.ActivityLifecycleCallbacks {

    private static final long EVERY_MS = 30_000;
    private static final int TIMEOUT_MS = 10_000;
    private static final Charset UTF8 = Charset.forName("UTF-8");

    private final Context app;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService net = Executors.newSingleThreadExecutor();
    private int resumed;
    private String screen;
    private String named;          // set by Konektbot.screen(…) for the current screen
    private boolean enabled = true;

    private final Runnable beat = new Runnable() {
        @Override
        public void run() {
            ping();
            main.postDelayed(this, EVERY_MS);
        }
    };

    Presence(Context context) {
        app = context.getApplicationContext();
    }

    void setEnabled(boolean on) {
        enabled = on;
        if (!on) main.removeCallbacks(beat);
    }

    void name(String name) {
        named = TextUtils.isEmpty(name) ? null : name.trim();
        if (named != null) screen = named;
        if (resumed > 0) restart();
    }

    String token() {
        return prefs().getString("token", null);
    }

    /** The chat page's own visitor token wins, so the live board and the chat are one visitor. */
    void remember(String token) {
        if (token != null && token.matches("[0-9a-f]{16}\\.[0-9a-f]{32}") && !token.equals(token())) {
            prefs().edit().putString("token", token).apply();
        }
    }

    private SharedPreferences prefs() {
        return app.getSharedPreferences("konektbot_" + Konektbot.key(), Context.MODE_PRIVATE);
    }

    private void restart() {
        main.removeCallbacks(beat);
        if (enabled) main.post(beat);
    }

    private static String label(Activity a) {
        CharSequence title = a.getTitle();
        CharSequence appName = a.getApplicationInfo().loadLabel(a.getPackageManager());
        if (!TextUtils.isEmpty(title) && !TextUtils.equals(title, appName)) return title.toString();
        String name = a.getClass().getSimpleName().replaceAll("Activity$", "");
        return name.isEmpty() ? "Home" : name;
    }

    @Override
    public void onActivityResumed(Activity a) {
        resumed++;
        if (a instanceof KonektbotActivity) {      // the chat page reports itself ("Chat")
            main.removeCallbacks(beat);
            return;
        }
        screen = named != null ? named : label(a);
        restart();
    }

    @Override
    public void onActivityPaused(Activity a) {
        resumed = Math.max(0, resumed - 1);
        named = null;
        if (resumed == 0) main.removeCallbacks(beat);
    }

    private void ping() {
        if (!enabled || screen == null || !Konektbot.isReady()) return;
        final String page = "app://" + app.getPackageName() + "/" + Uri.encode(screen);
        final String title = screen;
        final String token = token();
        net.execute(() -> {
            HttpURLConnection c = null;
            try {
                c = (HttpURLConnection) new URL(Konektbot.apiUrl() + "/v1/commerce/w/" + Konektbot.key() + "/presence").openConnection();
                c.setConnectTimeout(TIMEOUT_MS);
                c.setReadTimeout(TIMEOUT_MS);
                c.setRequestMethod("POST");
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json");
                c.setRequestProperty("Origin", Konektbot.baseUrl());
                if (token != null) c.setRequestProperty("Authorization", "Visitor " + token);
                JSONObject body = new JSONObject().put("page", page).put("title", title).put("referrer", "");
                try (OutputStream out = c.getOutputStream()) {
                    out.write(body.toString().getBytes(UTF8));
                }
                int status = c.getResponseCode();
                if (status == 401) {
                    prefs().edit().remove("token").apply();
                    return;
                }
                if (status != 200) return;
                String got = new JSONObject(read(c.getInputStream())).optString("token", "");
                if (!got.isEmpty() && !got.equals(token)) prefs().edit().putString("token", got).apply();
            } catch (Exception e) {
                // Offline or the server is busy: the next beat tries again.
            } finally {
                if (c != null) c.disconnect();
            }
        });
    }

    private static String read(InputStream in) throws java.io.IOException {
        try (InputStream s = in; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = s.read(buf)) > 0) out.write(buf, 0, n);
            return new String(out.toByteArray(), UTF8);
        }
    }

    @Override public void onActivityCreated(Activity a, Bundle b) { }
    @Override public void onActivityStarted(Activity a) { }
    @Override public void onActivityStopped(Activity a) { }
    @Override public void onActivitySaveInstanceState(Activity a, Bundle b) { }
    @Override public void onActivityDestroyed(Activity a) { }
}
