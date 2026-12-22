package ke.havenways.konektbot;

import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import java.util.regex.Pattern;

/**
 * Konektbot chat for Android apps.
 *
 * <pre>
 * // once, e.g. in Application.onCreate()
 * Konektbot.init(this, "wk_…");          // your key: Konektbot → Connect → Code
 *
 * // anywhere
 * Konektbot.open(context);                // the chat, full screen
 * </pre>
 *
 * Or put a {@link KonektbotButton} in a layout. The chat is the same one your
 * website shows: your assistant answers, your team replies from Konektbot, and
 * the visitor's chat is kept between app launches. While the app is open, the
 * screen someone is on shows in Konektbot under Live now.
 */
public final class Konektbot {

    static final String DEFAULT_BASE = "https://bot.h-konnekt.co.ke";
    static final String DEFAULT_API = "https://api.havenways.co.ke";
    private static final Pattern KEY = Pattern.compile("wk_[A-Za-z0-9_-]{10,40}");

    private static String key;
    private static String base = DEFAULT_BASE;
    private static String api = DEFAULT_API;
    private static Presence presence;

    private Konektbot() {
    }

    /** Set your chat key (Konektbot → Connect → Code, the data-key value). */
    public static synchronized void init(Context context, String widgetKey) {
        if (context == null) throw new IllegalArgumentException("Konektbot: context is null");
        if (widgetKey == null || !KEY.matcher(widgetKey.trim()).matches()) {
            throw new IllegalArgumentException("Konektbot: that isn't a chat key (it starts with wk_)");
        }
        key = widgetKey.trim();
        Context app = context.getApplicationContext();
        if (presence == null && app instanceof Application) {
            presence = new Presence(app);
            ((Application) app).registerActivityLifecycleCallbacks(presence);
        }
    }

    /** Open the chat, full screen. */
    public static void open(Context context) {
        if (key == null) throw new IllegalStateException("Konektbot: call Konektbot.init(context, key) first");
        Intent intent = new Intent(context, KonektbotActivity.class);
        if (!(context instanceof android.app.Activity)) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }

    /**
     * Name the screen shown under Live now (call in onResume). Without it the screen's
     * title is used, or the activity's name ("CheckoutActivity" → "Checkout").
     */
    public static void screen(String name) {
        if (presence != null) presence.name(name);
    }

    /** Turn Live now off (or back on) for this app. On by default. */
    public static void setLiveEnabled(boolean on) {
        if (presence != null) presence.setEnabled(on);
    }

    /** True after {@link #init}. */
    public static boolean isReady() {
        return key != null;
    }

    /** Only for testing against another Konektbot address. */
    public static void setBaseUrl(String url) {
        base = clean(url, DEFAULT_BASE);
    }

    /** Only for testing against another Konektbot API. */
    public static void setApiUrl(String url) {
        api = clean(url, DEFAULT_API);
    }

    private static String clean(String url, String fallback) {
        return url == null || url.trim().isEmpty() ? fallback : url.trim().replaceAll("/+$", "");
    }

    static String key() {
        return key;
    }

    static String baseUrl() {
        return base;
    }

    static String apiUrl() {
        return api;
    }

    /**
     * The chat page. ?app= lets the owner see this app under Connections; #t= opens the same
     * visitor's chat that Live now knows (the fragment never reaches a server log).
     */
    static String chatUrl(Context context) {
        String url = base + "/chat/" + key + "?app=" + Uri.encode(context.getPackageName());
        String token = presence != null ? presence.token() : null;
        return token != null ? url + "#t=" + token : url;
    }

    static void rememberToken(String token) {
        if (presence != null) presence.remember(token);
    }

    static String host() {
        return Uri.parse(base).getHost();
    }
}
