// SPDX-License-Identifier: GPL-3.0-or-later
package dev.tvrecents;

import android.app.Application;

public final class RecentsApp extends Application {
    @Override public void onCreate() {
        super.onCreate();
        // Task ids restart after a reboot, so thumbnails from a previous run could land on the wrong app.
        Thumbs.clear(this);
    }
}
