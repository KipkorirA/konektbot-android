package ke.havenways.konektbot;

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
 * the visitor's chat is kept between app launches.
 */
public final class Konektbot {

    static final String DEFAULT_BASE = "https://bot.h-konnekt.co.ke";
    private static final Pattern KEY = Pattern.compile("wk_[A-Za-z0-9_-]{10,40}");

    private static String key;
    private static String base = DEFAULT_BASE;

    private Konektbot() {
    }

    /** Set your chat key (Konektbot → Connect → Code, the data-key value). */
    public static void init(Context context, String widgetKey) {
        if (context == null) throw new IllegalArgumentException("Konektbot: context is null");
        if (widgetKey == null || !KEY.matcher(widgetKey.trim()).matches()) {
            throw new IllegalArgumentException("Konektbot: that isn't a chat key (it starts with wk_)");
        }
        key = widgetKey.trim();
    }

    /** Only for testing against another Konektbot address. */
    public static void setBaseUrl(String url) {
        base = url == null || url.trim().isEmpty() ? DEFAULT_BASE : url.trim().replaceAll("/+$", "");
    }

    /** Open the chat, full screen. */
    public static void open(Context context) {
        if (key == null) throw new IllegalStateException("Konektbot: call Konektbot.init(context, key) first");
        Intent intent = new Intent(context, KonektbotActivity.class);
        if (!(context instanceof android.app.Activity)) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }

    /** True after {@link #init}. */
    public static boolean isReady() {
        return key != null;
    }

    /** The chat page; ?app= lets the owner see this app under Connections. */
    static String chatUrl(Context context) {
        return base + "/chat/" + key + "?app=" + Uri.encode(context.getPackageName());
    }

    static String host() {
        return Uri.parse(base).getHost();
    }
}
