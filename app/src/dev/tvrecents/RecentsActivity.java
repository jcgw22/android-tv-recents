// SPDX-License-Identifier: GPL-3.0-or-later
package dev.tvrecents;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.widget.TextView;

import java.util.List;

public final class RecentsActivity extends Activity {
    private static final long ENTER_MS = 250;
    private static final long EMPTY_FINISH_MS = 900;

    private CardRow row;
    private TextView empty;
    private boolean launching;
    private boolean removing;   // Keys wait for the dismiss animation, which then changes focus.
    private int pressedKey = KeyEvent.KEYCODE_UNKNOWN;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        setContentView(R.layout.activity_recents);
        row = findViewById(R.id.row);
        empty = findViewById(R.id.empty);
        loadTasks();
    }

    private void loadTasks() {
        new Thread(new Runnable() {
            @Override public void run() {
                // AOSP starts on the second card when opened over an app, as a quick switch.
                final int initial = Thumbs.foregroundTask(RecentsActivity.this) != null ? 1 : 0;
                final List<Tasks.Item> tasks = Tasks.load(RecentsActivity.this);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        show(tasks, initial);
                    }
                });
            }
        }, "load-tasks").start();
    }

    private void show(List<Tasks.Item> tasks, int initial) {
        if (isFinishing()) return;
        row.setTasks(tasks, initial);
        if (tasks.isEmpty()) {
            showEmpty();
            return;
        }
        row.setAlpha(0f);
        row.setTranslationY(getResources().getDimension(R.dimen.home_shift) / 3f);
        row.animate().alpha(1f).translationY(0f).setDuration(ENTER_MS)
                .setInterpolator(AnimationUtils.loadInterpolator(this,
                        android.R.interpolator.fast_out_slow_in)).start();
    }

    private void showEmpty() {
        empty.setVisibility(View.VISIBLE);
        empty.postDelayed(new Runnable() {
            @Override public void run() {
                close();
            }
        }, EMPTY_FINISH_MS);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        close();   // A second double-tap toggles Recents closed.
    }

    @Override protected void onStop() {
        super.onStop();
        if (!isFinishing()) close();   // Home or anything else covered us.
    }

    private void close() {
        finish();
        overridePendingTransition(0, 0);
    }

    @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (removing && keyCode != KeyEvent.KEYCODE_BACK) return true;
        TaskCard card = row.focused();
        boolean dismissing = card != null && card.isDismissing();
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
                if (!dismissing) row.move(-1);
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (!dismissing) row.move(1);
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (card != null) card.setDismissing(true);
                return true;
            case KeyEvent.KEYCODE_DPAD_UP:
                if (card != null) card.setDismissing(false);
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
            case KeyEvent.KEYCODE_BACK:
                if (event.getRepeatCount() == 0) pressedKey = keyCode;
                return true;
            case KeyEvent.KEYCODE_RECENT_APPS:
                close();
                return true;
            default:
                return super.onKeyDown(keyCode, event);
        }
    }

    /** Acts on release: closing on press would hand the key-up to whatever is underneath. */
    @Override public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (keyCode != pressedKey) return super.onKeyUp(keyCode, event);
        pressedKey = KeyEvent.KEYCODE_UNKNOWN;
        TaskCard card = row.focused();
        boolean dismissing = card != null && card.isDismissing();
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (dismissing) card.setDismissing(false); else close();
        } else if (!removing && card != null) {
            if (dismissing) dismiss(card); else launch(card);
        }
        return true;
    }

    private void launch(TaskCard card) {
        if (launching) return;
        launching = true;
        Tasks.launch(this, card.item);
        close();
    }

    private void dismiss(TaskCard card) {
        final int id = card.item.id;
        removing = true;
        card.animateDismiss(new Runnable() {
            @Override public void run() {
                removing = false;
                Tasks.remove(id);
                Thumbs.delete(RecentsActivity.this, id);
                row.removeFocused();
                if (row.isEmpty()) showEmpty();
            }
        });
    }
}
