// SPDX-License-Identifier: GPL-3.0-or-later
package dev.tvrecents;

import android.app.ActivityManager;
import android.app.ActivityTaskManager;
import android.app.IActivityTaskManager;
import android.app.WindowConfiguration;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.hardware.HardwareBuffer;
import android.util.Log;
import android.window.TaskSnapshot;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

/**
 * Android disables the task snapshot cache on leanback devices, so nothing ever records what a
 * backgrounded app looked like. takeTaskSnapshot(id, false) still works for a visible task, so
 * thumbnails are captured here and kept on disk by task id.
 */
final class Thumbs {
    private static final String TAG = "TvRecents";
    private static final int WIDTH = 568;   // Focused card width at 320dpi.
    private static final int HEIGHT = 320;
    private static final int BLACK_LUMA = 12;

    private Thumbs() {}

    private static File dir(Context c) {
        File d = new File(c.getCacheDir(), "thumbs");
        d.mkdirs();
        return d;
    }

    private static File file(Context c, int taskId) {
        return new File(dir(c), taskId + ".jpg");
    }

    static void clear(Context c) {
        File[] files = dir(c).listFiles();
        if (files != null) for (File f : files) f.delete();
    }

    static void delete(Context c, int taskId) {
        file(c, taskId).delete();
    }

    static Bitmap load(Context c, int taskId) {
        File f = file(c, taskId);
        return f.exists() ? BitmapFactory.decodeFile(f.getPath()) : null;
    }

    /** Returns the visible standard (non-home) task, or null when there is none. */
    static ActivityManager.RunningTaskInfo foregroundTask(Context c) {
        try {
            List<ActivityManager.RunningTaskInfo> tasks =
                    ActivityTaskManager.getService().getTasks(1, false, false, -1);
            if (tasks.isEmpty()) return null;
            ActivityManager.RunningTaskInfo t = tasks.get(0);
            boolean standard = t.configuration.windowConfiguration.getActivityType()
                    == WindowConfiguration.ACTIVITY_TYPE_STANDARD;
            return standard && t.isVisible ? t : null;
        } catch (Exception e) {
            Log.w(TAG, "getTasks failed", e);
            return null;
        }
    }

    static void captureForeground(Context c) {
        ActivityManager.RunningTaskInfo task = foregroundTask(c);
        if (task == null) return;
        HardwareBuffer buffer = null;
        try {
            IActivityTaskManager atm = ActivityTaskManager.getService();
            TaskSnapshot snapshot = atm.takeTaskSnapshot(task.taskId, false);
            if (snapshot == null) return;
            buffer = snapshot.getHardwareBuffer();
            Bitmap hw = Bitmap.wrapHardwareBuffer(buffer, snapshot.getColorSpace());
            if (hw == null) return;
            Bitmap scaled = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
            new Canvas(scaled).drawBitmap(hw.copy(Bitmap.Config.ARGB_8888, false), null,
                    new Rect(0, 0, WIDTH, HEIGHT), new Paint(Paint.FILTER_BITMAP_FLAG));
            hw.recycle();
            File out = file(c, task.taskId);
            if (isBlack(scaled)) {
                // DRM video reads back black; a stale frame or the app banner beats an empty card.
                out.delete();
            } else {
                File tmp = new File(out.getPath() + ".tmp");
                try (FileOutputStream os = new FileOutputStream(tmp)) {
                    scaled.compress(Bitmap.CompressFormat.JPEG, 85, os);
                }
                tmp.renameTo(out);
            }
            scaled.recycle();
        } catch (Exception e) {
            Log.w(TAG, "capture failed for task " + task.taskId, e);
        } finally {
            if (buffer != null) buffer.close();
        }
    }

    private static boolean isBlack(Bitmap b) {
        for (int y = 8; y < b.getHeight(); y += 16) {
            for (int x = 8; x < b.getWidth(); x += 16) {
                int p = b.getPixel(x, y);
                int luma = (((p >> 16) & 255) * 3 + ((p >> 8) & 255) * 6 + (p & 255)) / 10;
                if (luma > BLACK_LUMA) return false;
            }
        }
        return true;
    }
}
