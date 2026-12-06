package cn.gdcp.timetable;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.JSONObject;

public final class HitokotoClient {
    private static final String PREF_FILE = "school";
    private static final String KEY_TEXT = "hitokotoText";
    private static final String KEY_FROM = "hitokotoFrom";
    private static final String KEY_FETCHED_AT = "hitokotoFetchedAt";
    private static final String KEY_OPTION = "hitokotoOption";
    private static final long CACHE_TTL_MS = 60L * 60L * 1000L;
    private static final long MIN_MANUAL_INTERVAL_MS = 1500L;

    public static final String[] OPTIONS = {
        "开启 · 全部",
        "开启 · 文学",
        "开启 · 诗词",
        "开启 · 哲学",
        "开启 · 动画",
        "关闭",
    };

    private static final String[] CATEGORY_CODES = {
        "",
        "d",
        "i",
        "k",
        "a",
        "",
    };

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final AtomicBoolean BUSY = new AtomicBoolean(false);
    private static volatile long lastManualAttemptAt = 0L;

    private HitokotoClient() {}

    public static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE);
    }

    public static int optionIndex(Context context) {
        int idx = prefs(context).getInt(KEY_OPTION, 0);
        return (idx >= 0 && idx < OPTIONS.length) ? idx : 0;
    }

    public static boolean isEnabled(Context context) {
        return optionIndex(context) < OPTIONS.length - 1;
    }

    public static void setOptionIndex(Context context, int index) {
        int safe = Math.max(0, Math.min(OPTIONS.length - 1, index));
        prefs(context).edit().putInt(KEY_OPTION, safe).apply();
        if (safe < OPTIONS.length - 1) {
            fetchAsync(context, true, null);
        } else {
            BaseWidgetProvider.updateAll(context.getApplicationContext());
        }
    }

    public static String text(Context context) {
        return prefs(context).getString(KEY_TEXT, "");
    }

    public static String source(Context context) {
        String raw = prefs(context).getString(KEY_FROM, "").trim();
        if (raw.equalsIgnoreCase("null")) return "";
        if (raw.startsWith("null《")) raw = raw.substring(4).trim();
        else if (raw.startsWith("null ")) raw = raw.substring(5).trim();
        int open = raw.indexOf('《');
        if (open > 0 && raw.endsWith("》")) {
            String who = raw.substring(0, open).trim();
            String work = raw.substring(open + 1, raw.length() - 1).trim();
            return formatAttribution(who, work);
        }
        return raw;
    }

    private static String formatAttribution(String fromWho, String from) {
        String who = fromWho == null ? "" : fromWho.trim();
        String work = from == null ? "" : from.trim();
        if ("null".equalsIgnoreCase(who)) who = "";
        if ("null".equalsIgnoreCase(work)) work = "";
        if (!who.isEmpty() && !work.isEmpty()) {
            if (who.equalsIgnoreCase(work) || work.contains(who)) {
                return "《" + work + "》";
            }
            if (who.contains(work)) {
                return who;
            }
            return who + "《" + work + "》";
        }
        if (!work.isEmpty()) return "《" + work + "》";
        return who;
    }

    private static String cleanJsonString(JSONObject obj, String key) {
        if (obj.isNull(key)) return "";
        String val = obj.optString(key, "").trim();
        return "null".equalsIgnoreCase(val) ? "" : val;
    }

    public static String widgetLine(Context context) {
        if (!isEnabled(context)) return "";
        String t = text(context).trim();
        if (t.isEmpty()) return "";
        String s = source(context).trim();
        return s.isEmpty() ? ("「" + t + "」") : ("「" + t + "」—— " + s);
    }

    public static void fetchIfStale(Context context) {
        if (!isEnabled(context)) return;
        SharedPreferences p = prefs(context);
        long last = p.getLong(KEY_FETCHED_AT, 0L);
        String cached = p.getString(KEY_TEXT, "");
        if (cached.isEmpty() || System.currentTimeMillis() - last >= CACHE_TTL_MS) {
            fetchAsync(context, false, null);
        }
    }

    public static void fetchAsync(Context context, boolean force, Runnable onDone) {
        final Context app = context.getApplicationContext();
        if (!isEnabled(app)) {
            if (onDone != null) MAIN.post(onDone);
            return;
        }
        long now = System.currentTimeMillis();
        if (force && now - lastManualAttemptAt < MIN_MANUAL_INTERVAL_MS) {
            if (onDone != null) MAIN.post(onDone);
            return;
        }
        if (force) lastManualAttemptAt = now;
        if (!BUSY.compareAndSet(false, true)) {
            if (onDone != null) MAIN.post(onDone);
            return;
        }
        final int opt = optionIndex(app);
        final String cat = CATEGORY_CODES[opt];
        EXECUTOR.execute(() -> {
            boolean updated = false;
            HttpURLConnection conn = null;
            try {
                String urlStr = cat.isEmpty()
                    ? "https://v1.hitokoto.cn/?encode=json"
                    : "https://v1.hitokoto.cn/?encode=json&c=" + cat;
                conn = (HttpURLConnection) new URL(urlStr).openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                conn.setRequestProperty("Accept", "application/json");
                conn.setRequestProperty("User-Agent", "GDCP-Timetable/3.2");
                if (conn.getResponseCode() == HttpURLConnection.HTTP_OK) {
                    StringBuilder sb = new StringBuilder();
                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = reader.readLine()) != null) sb.append(line);
                    }
                    JSONObject obj = new JSONObject(sb.toString());
                    String sentence = cleanJsonString(obj, "hitokoto");
                    if (!sentence.isEmpty()) {
                        String from = cleanJsonString(obj, "from");
                        String fromWho = cleanJsonString(obj, "from_who");
                        String attribution = formatAttribution(fromWho, from);
                        prefs(app).edit()
                            .putString(KEY_TEXT, sentence)
                            .putString(KEY_FROM, attribution)
                            .putLong(KEY_FETCHED_AT, System.currentTimeMillis())
                            .apply();
                        updated = true;
                    }
                }
            } catch (Exception ignored) {
                // Keep cached quote silently when offline or timed out.
            } finally {
                if (conn != null) conn.disconnect();
                BUSY.set(false);
            }
            if (updated) {
                BaseWidgetProvider.updateAll(app);
            }
            if (onDone != null) {
                MAIN.post(onDone);
            }
        });
    }
}
