package com.personal.forwarder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;
import android.telephony.TelephonyManager;

public class CallReceiver extends BroadcastReceiver {
    static String lookupName(Context c, String number) {
        if (number == null || number.length() == 0) return null;
        try {
            Uri u = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number));
            Cursor cur = c.getContentResolver().query(u, new String[]{ContactsContract.PhoneLookup.DISPLAY_NAME}, null, null, null);
            if (cur != null) {
                try {
                    if (cur.moveToFirst()) return cur.getString(0);
                } finally { cur.close(); }
            }
        } catch (Exception ignored) { }
        return null;
    }

    @Override
    public void onReceive(Context ctx, Intent intent) {
        if (!TelephonyManager.ACTION_PHONE_STATE_CHANGED.equals(intent.getAction())) return;
        Store.lang(ctx);
        if (!Store.enabled(ctx)) return;
        final Context app = ctx.getApplicationContext();
        String state = intent.getStringExtra(TelephonyManager.EXTRA_STATE);
        String number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER);
        if (state == null) return;
        final SharedPreferences sp = Store.p(app);

        if (TelephonyManager.EXTRA_STATE_RINGING.equals(state)) {
            boolean ringing = sp.getBoolean("c_ringing", false);
            String savedNum = sp.getString("c_num", "");
            boolean alerted = sp.getBoolean("c_alerted", false);
            if (!ringing) {
                sp.edit().putBoolean("c_ringing", true).putBoolean("c_answered", false)
                        .putBoolean("c_alerted", false).putString("c_num", "").apply();
                savedNum = ""; alerted = false;
            }
            if (number != null && number.length() > 0) {
                sp.edit().putString("c_num", number).apply();
                savedNum = number;
            }
            if (!alerted && savedNum.length() > 0) {
                sp.edit().putBoolean("c_alerted", true).apply();
                sendCall(app, "ringing", savedNum);
            } else if (!alerted) {
                // Number not delivered yet: wait a few seconds for the second broadcast.
                final PendingResult pr = goAsync();
                new Thread(new Runnable() {
                    public void run() {
                        try {
                            Thread.sleep(3500);
                            String n = sp.getString("c_num", "");
                            if (sp.getBoolean("c_ringing", false) && !sp.getBoolean("c_alerted", false)) {
                                sp.edit().putBoolean("c_alerted", true).apply();
                                sendCall(app, "ringing", n);
                            }
                        } catch (InterruptedException ignored) {
                        } finally { pr.finish(); }
                    }
                }).start();
            }
        } else if (TelephonyManager.EXTRA_STATE_OFFHOOK.equals(state)) {
            if (sp.getBoolean("c_ringing", false) && !sp.getBoolean("c_answered", false)) {
                sp.edit().putBoolean("c_answered", true).apply();
            }
        } else if (TelephonyManager.EXTRA_STATE_IDLE.equals(state)) {
            if (sp.getBoolean("c_ringing", false)) {
                final boolean answered = sp.getBoolean("c_answered", false);
                final String n = sp.getString("c_num", "");
                final boolean alerted = sp.getBoolean("c_alerted", false);
                sp.edit().putBoolean("c_ringing", false).putBoolean("c_answered", false)
                        .putBoolean("c_alerted", false).putString("c_num", "").apply();
                if (!answered) {
                    sendCall(app, "missed", n);
                } else if (!alerted) {
                    sendCall(app, "answered", n);
                }
            }
        }
    }

    static void sendCall(final Context app, final String kind, final String number) {
        Thread t = new Thread(new Runnable() {
            public void run() {
                Store.deliver(app, Formatter.call(kind, number, lookupName(app, number), System.currentTimeMillis()));
            }
        });
        t.start();
        // Missed/ringing alerts are tiny; give the thread a moment so the process isn't reaped mid-send.
        try { t.join(9000); } catch (InterruptedException ignored) { }
    }
}
