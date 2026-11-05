// SPDX-License-Identifier: GPL-3.0-or-later
package dev.tvrecents;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Outline;
import android.graphics.drawable.TransitionDrawable;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.animation.AnimationUtils;
import android.view.animation.Interpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** One recents card; focus and dismiss animations follow AOSP's TaskCardView. */
public final class TaskCard extends LinearLayout {
    private static final long SHORT_MS = 200;
    private static final long LONG_MS = 400;
    private static final long FOCUS_MS = 150;
    private static final float UNFOCUSED_ICON_ALPHA = 0.5f;

    private View info;
    private View thumbFrame;
    private ImageView dismissIcon;
    private TextView dismissText;
    private TransitionDrawable dismissDrawable;
    private Interpolator fastOutSlowIn;
    private float shift;
    private boolean dismissing;

    Tasks.Item item;

    public TaskCard(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override protected void onFinishInflate() {
        super.onFinishInflate();
        info = findViewById(R.id.info);
        thumbFrame = findViewById(R.id.thumb_frame);
        dismissIcon = findViewById(R.id.dismiss_icon);
        dismissText = findViewById(R.id.dismiss_text);
        dismissDrawable = (TransitionDrawable) dismissIcon.getDrawable();
        dismissDrawable.setCrossFadeEnabled(true);
        Resources res = getResources();
        shift = res.getDimension(R.dimen.dismiss_shift);
        fastOutSlowIn = AnimationUtils.loadInterpolator(getContext(),
                android.R.interpolator.fast_out_slow_in);
        final float radius = res.getDimension(R.dimen.corner_radius);
        thumbFrame.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
            }
        });
        thumbFrame.setClipToOutline(true);
    }

    void bind(Tasks.Item task) {
        item = task;
        ((TextView) findViewById(R.id.title)).setText(task.label);
        ImageView thumb = findViewById(R.id.thumb);
        ImageView banner = findViewById(R.id.banner);
        if (task.thumbnail != null) {
            thumb.setImageBitmap(task.thumbnail);
            thumb.setVisibility(VISIBLE);
        } else {
            banner.setImageDrawable(task.banner);
            banner.setVisibility(VISIBLE);
        }
    }

    /** Scale pivot: the middle of the thumbnail, not of the card with its dismiss area. */
    float pivot() {
        return thumbFrame.getTop() + thumbFrame.getHeight() / 2f;
    }

    void setFocusedCard(boolean focused, float scale, float z) {
        setPivotX(getWidth() / 2f);
        setPivotY(pivot());
        animate().scaleX(scale).scaleY(scale).z(z).setDuration(FOCUS_MS).start();
        dismissIcon.animate().alpha(focused ? UNFOCUSED_ICON_ALPHA : 0f).setDuration(FOCUS_MS).start();
    }

    boolean isDismissing() {
        return dismissing;
    }

    void setDismissing(boolean on) {
        if (dismissing == on) return;
        dismissing = on;
        animateCard(on ? shift : 0f, on ? 0.5f : 1f, SHORT_MS, null);
        dismissText.animate().alpha(on ? 1f : 0f).setDuration(SHORT_MS)
                .setInterpolator(fastOutSlowIn).start();
        dismissIcon.animate().alpha(on ? 1f : UNFOCUSED_ICON_ALPHA).setDuration(SHORT_MS)
                .setInterpolator(fastOutSlowIn).start();
        if (on) {
            dismissDrawable.startTransition((int) SHORT_MS);
        } else {
            dismissDrawable.reverseTransition((int) SHORT_MS);
        }
    }

    void animateDismiss(Runnable end) {
        dismissText.animate().alpha(0f).setDuration(SHORT_MS).start();
        dismissIcon.animate().alpha(0f).setDuration(SHORT_MS).start();
        animateCard(shift * 2f, 0f, LONG_MS, end);
    }

    private void animateCard(float y, float alpha, long ms, Runnable end) {
        info.animate().translationY(y).alpha(alpha).setDuration(ms).setInterpolator(fastOutSlowIn).start();
        android.view.ViewPropertyAnimator thumb = thumbFrame.animate().translationY(y).alpha(alpha)
                .setDuration(ms).setInterpolator(fastOutSlowIn);
        if (end != null) thumb.withEndAction(end);
        thumb.start();
    }
}
