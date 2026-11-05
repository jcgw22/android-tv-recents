// SPDX-License-Identifier: GPL-3.0-or-later
package dev.tvrecents;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Fired by homewatch on the first Home press, while the app being left is still on screen. */
public final class CaptureReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        final PendingResult result = goAsync();
        final Context app = context.getApplicationContext();
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    Thumbs.captureForeground(app);
                } finally {
                    result.finish();
                }
            }
        }, "capture").start();
    }
}
