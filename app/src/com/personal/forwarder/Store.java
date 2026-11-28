package com.personal.forwarder;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.HashSet;
import java.util.Set;
import org.json.JSONArray;

/** Settings and a small retry queue for messages that could not be delivered. */
public class Store {
    static SharedPreferences p(Context c) {
        return c.getApplicationContext().getSharedPreferences("fwd", Context.MODE_PRIVATE);
    }
    public static String token(Context c) { return p(c).getString("token", ""); }
    public static String chat(Context c) { return p(c).getString("chat", ""); }
    public static boolean enabled(Context c) { return p(c).getBoolean("enabled", false); }
    public static boolean notifOn(Context c) { return p(c).getBoolean("notif_on", false); }
    public static Set<String> apps(Context c) { return new HashSet<>(p(c).getStringSet("apps", new HashSet<String>())); }
    public static void setApps(Context c, Set<String> s) { p(c).edit().putStringSet("apps", new HashSet<>(s)).apply(); }
    public static String lang(Context c) {
        String l = p(c).getString("lang", null);
        if (l == null) l = java.util.Locale.getDefault().getLanguage().equals("ar") ? "ar" : "en";
        T.lang = l;
        return l;
    }
    public static void setLang(Context c, String l) { p(c).edit().putString("lang", l).apply(); T.lang = l; }
    public static boolean smsBody(Context c) { return p(c).getBoolean("sms_body", true); }
    public static boolean configured(Context c) { return token(c).length() > 0 && chat(c).length() > 0; }

    public static synchronized void enqueue(Context c, String text) {
        try {
            JSONArray a = new JSONArray(p(c).getString("queue", "[]"));
            a.put(text);
            JSONArray b = new JSONArray();
            for (int i = Math.max(0, a.length() - 200); i < a.length(); i++) b.put(a.getString(i));
            p(c).edit().putString("queue", b.toString()).apply();
        } catch (Exception ignored) { }
    }

    /** Try to deliver queued items; stops at the first failure. */
    public static synchronized void flush(Context c) {
        try {
            if (!configured(c)) return;
            JSONArray a = new JSONArray(p(c).getString("queue", "[]"));
            int sent = 0;
            while (sent < a.length()) {
                Telegram.Result r = Telegram.sendMessage(token(c), chat(c), a.getString(sent));
                if (!r.ok) break;
                sent++;
            }
            if (sent > 0) {
                JSONArray rest = new JSONArray();
                for (int i = sent; i < a.length(); i++) rest.put(a.getString(i));
                p(c).edit().putString("queue", rest.toString()).apply();
            }
        } catch (Exception ignored) { }
    }

    /** Send now; if it fails, keep it for the service to retry. */
    public static void deliver(Context c, String text) {
        if (!configured(c) || !enabled(c)) return;
        flush(c);
        Telegram.Result r = Telegram.sendMessage(token(c), chat(c), text);
        if (!r.ok) enqueue(c, text);
    }
}
