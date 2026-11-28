package com.personal.forwarder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context ctx, Intent intent) {
        if (Store.enabled(ctx) && Store.configured(ctx)) {
            try { ForwardService.start(ctx); } catch (Exception ignored) { }
        }
    }
}
