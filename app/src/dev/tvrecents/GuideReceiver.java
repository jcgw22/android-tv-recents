// SPDX-License-Identifier: GPL-3.0-or-later
package dev.tvrecents;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.view.KeyEvent;

/** Receives the Guide key from the system's global key table and toggles Recents. */
public final class GuideReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_GLOBAL_BUTTON.equals(intent.getAction())) return;
        KeyEvent event = intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
        if (event == null) return;
        Context app = context.getApplicationContext();
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            CaptureReceiver.capture(app, goAsync());
        } else if (event.getAction() == KeyEvent.ACTION_UP && !event.isCanceled()) {
            app.startActivity(new Intent(app, RecentsActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }
    }
}
