// SPDX-License-Identifier: GPL-3.0-or-later
package dev.tvrecents;

import android.app.ActivityManager;
import android.app.ActivityOptions;
import android.app.ActivityTaskManager;
import android.app.WindowConfiguration;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.os.UserHandle;
import android.util.Log;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class Tasks {
    private static final String TAG = "TvRecents";
    private static final int MAX_TASKS = 30;

    static final class Item {
        int id;
        String pkg;
        Intent baseIntent;
        boolean restored;   // Reloaded after a reboot, so it has no activities yet.
        CharSequence label;
        Drawable banner;
        Bitmap thumbnail;
    }

    private Tasks() {}

    static List<Item> load(Context c) {
        List<Item> items = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        try {
            List<ActivityManager.RecentTaskInfo> recents = ActivityTaskManager.getService()
                    .getRecentTasks(MAX_TASKS, ActivityManager.RECENT_IGNORE_UNAVAILABLE,
                            UserHandle.myUserId()).getList();
            for (ActivityManager.RecentTaskInfo t : recents) {
                int type = t.configuration.windowConfiguration.getActivityType();
                if (type == WindowConfiguration.ACTIVITY_TYPE_HOME
                        || type == WindowConfiguration.ACTIVITY_TYPE_RECENTS
                        || t.baseIntent.getComponent() == null) {
                    continue;
                }
                // Reopening a restored app starts a new task, and the old entry stays in the list.
                String pkg = t.baseIntent.getComponent().getPackageName();
                if (seen.add(pkg) || t.numActivities > 0) items.add(toItem(c, t));
            }
        } catch (Exception e) {
            Log.w(TAG, "getRecentTasks failed", e);
        }
        return items;
    }

    private static Item toItem(Context c, ActivityManager.RecentTaskInfo t) {
        PackageManager pm = c.getPackageManager();
        String pkg = t.baseIntent.getComponent().getPackageName();
        Item item = new Item();
        item.id = t.taskId;
        item.pkg = pkg;
        item.baseIntent = t.baseIntent;
        item.restored = t.numActivities == 0;
        item.thumbnail = Thumbs.load(c, t.taskId);
        try {
            item.label = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0));
        } catch (PackageManager.NameNotFoundException e) {
            item.label = pkg;
        }
        item.banner = banner(pm, t.baseIntent, pkg);
        return item;
    }

    private static Drawable banner(PackageManager pm, Intent intent, String pkg) {
        Intent launch = new Intent(intent).setFlags(0);
        try {
            Drawable d = pm.getActivityBanner(launch);
            if (d == null) d = pm.getApplicationBanner(pkg);
            return d != null ? d : pm.getActivityIcon(launch);
        } catch (PackageManager.NameNotFoundException e) {
            return pm.getDefaultActivityIcon();
        }
    }

    static void launch(Context c, Item item) {
        // The system recreates a restored task as its original app. That app is in the background,
        // so Android 14 blocks the start, and it still reports success (102 is mapped to 0).
        if (item.restored) {
            startApp(c, item);
            return;
        }
        try {
            ActivityTaskManager.getService()
                    .startActivityFromRecents(item.id, ActivityOptions.makeBasic().toBundle());
        } catch (Exception e) {
            Log.w(TAG, "startActivityFromRecents threw for task " + item.id, e);
            startApp(c, item);
        }
    }

    private static void startApp(Context c, Item item) {
        PackageManager pm = c.getPackageManager();
        Intent intent = pm.getLeanbackLaunchIntentForPackage(item.pkg);
        if (intent == null) intent = pm.getLaunchIntentForPackage(item.pkg);
        if (intent == null) intent = new Intent(item.baseIntent);
        try {
            c.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception e) {
            Log.w(TAG, "could not start " + item.pkg, e);
        }
    }

    static void remove(int taskId) {
        try {
            ActivityTaskManager.getService().removeTask(taskId);
        } catch (Exception e) {
            Log.w(TAG, "remove failed for task " + taskId, e);
        }
    }
}
