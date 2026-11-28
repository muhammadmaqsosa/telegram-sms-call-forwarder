package com.personal.forwarder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import java.util.LinkedHashMap;
import java.util.Map;

public class SmsReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(final Context ctx, Intent intent) {
        if (!Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(intent.getAction())) return;
        Store.lang(ctx);
        if (!Store.enabled(ctx)) return;
        SmsMessage[] msgs = Telephony.Sms.Intents.getMessagesFromIntent(intent);
        if (msgs == null || msgs.length == 0) return;
        final Map<String, StringBuilder> bySender = new LinkedHashMap<>();
        long ts = System.currentTimeMillis();
        for (SmsMessage m : msgs) {
            if (m == null) continue;
            String from = m.getDisplayOriginatingAddress();
            if (from == null) from = "غير معروف";
            StringBuilder sb = bySender.get(from);
            if (sb == null) { sb = new StringBuilder(); bySender.put(from, sb); }
            String b = m.getDisplayMessageBody();
            if (b != null) sb.append(b);
            ts = m.getTimestampMillis() > 0 ? m.getTimestampMillis() : ts;
        }
        final long when = ts;
        final boolean includeBody = Store.smsBody(ctx);
        final PendingResult pr = goAsync();
        final Context app = ctx.getApplicationContext();
        new Thread(new Runnable() {
            public void run() {
                try {
                    for (Map.Entry<String, StringBuilder> e : bySender.entrySet()) {
                        Store.deliver(app, Formatter.sms(e.getKey(), e.getValue().toString(), when, includeBody));
                    }
                } finally {
                    pr.finish();
                }
            }
        }).start();
    }
}
