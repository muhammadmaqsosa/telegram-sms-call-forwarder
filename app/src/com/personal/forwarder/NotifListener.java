package com.personal.forwarder;

import android.app.Notification;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Forwards notifications of the apps the user ticked in the picker. Nothing is forwarded by default. */
public class NotifListener extends NotificationListenerService {
    private static final Map<String, Long> recent = new LinkedHashMap<String, Long>() {
        protected boolean removeEldestEntry(Map.Entry<String, Long> e) { return size() > 60; }
    };

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        try {
            final Context app = getApplicationContext();
            Store.lang(app);
            if (sbn == null || !Store.enabled(app) || !Store.notifOn(app)) return;
            String pkg = sbn.getPackageName();
            if (pkg == null || pkg.equals(getPackageName())) return;
            Set<String> sel = Store.apps(app);
            if (!sel.contains(pkg)) return;
            Notification n = sbn.getNotification();
            if (n == null) return;
            if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
            Bundle x = n.extras;
            if (x == null) return;
            String title = str(x.getCharSequence(Notification.EXTRA_TITLE));
            String text = str(x.getCharSequence(Notification.EXTRA_BIG_TEXT));
            if (text.length() == 0) text = str(x.getCharSequence(Notification.EXTRA_TEXT));
            CharSequence[] lines = x.getCharSequenceArray(Notification.EXTRA_TEXT_LINES);
            if (text.length() == 0 && lines != null) {
                StringBuilder sb = new StringBuilder();
                for (CharSequence c : lines) { if (c != null) sb.append(c).append('\n'); }
                text = sb.toString().trim();
            }
            if (title.length() == 0 && text.length() == 0) return;
            String key = pkg + "|" + title + "|" + text;
            long now = System.currentTimeMillis();
            synchronized (recent) {
                Long last = recent.get(key);
                if (last != null && now - last < 5000) return;
                recent.put(key, now);
            }
            String label = pkg;
            try {
                PackageManager pm = getPackageManager();
                ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                label = String.valueOf(pm.getApplicationLabel(ai));
            } catch (Exception ignored) { }
            final String msg = Formatter.notification(label, title, text, sbn.getPostTime() > 0 ? sbn.getPostTime() : now);
            new Thread(new Runnable() {
                public void run() { Store.deliver(app, msg); }
            }).start();
        } catch (Exception ignored) { }
    }

    private static String str(CharSequence c) { return c == null ? "" : c.toString(); }
}
