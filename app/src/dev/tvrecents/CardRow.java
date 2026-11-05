// SPDX-License-Identifier: GPL-3.0-or-later
package dev.tvrecents;

import android.content.Context;
import android.content.res.Resources;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.widget.FrameLayout;

import java.util.ArrayList;
import java.util.List;

/**
 * The focused card stays centred and the row slides behind it. As in AOSP (layoutDirection=rtl on
 * the grid) the newest task sits furthest right, so older tasks are reached by pressing Left.
 */
public final class CardRow extends FrameLayout {
    private static final long MOVE_MS = 150;
    private static final int RIGHT_TO_LEFT = -1;

    private final List<TaskCard> cards = new ArrayList<>();
    private final float step;
    private final float focusGap;
    private final float focusedScale;
    private final float z;
    private final float zDelta;
    private int focus;

    public CardRow(Context context, AttributeSet attrs) {
        super(context, attrs);
        Resources res = context.getResources();
        float width = res.getDimension(R.dimen.card_width);
        float delta = res.getDimension(R.dimen.focused_card_delta);
        step = width + res.getDimension(R.dimen.card_spacing);
        focusGap = delta / 2f;
        focusedScale = (width + delta) / width;
        z = res.getDimension(R.dimen.unselected_z);
        zDelta = res.getDimension(R.dimen.selected_z_delta);
    }

    void setTasks(List<Tasks.Item> tasks, int initialFocus) {
        removeAllViews();
        cards.clear();
        LayoutInflater inflater = LayoutInflater.from(getContext());
        int top = getResources().getDimensionPixelOffset(R.dimen.row_top);
        for (Tasks.Item task : tasks) {
            TaskCard card = (TaskCard) inflater.inflate(R.layout.card, this, false);
            card.bind(task);
            LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT,
                    Gravity.TOP | Gravity.CENTER_HORIZONTAL);
            lp.topMargin = top;
            addView(card, lp);
            cards.add(card);
        }
        focus = Math.max(0, Math.min(initialFocus, cards.size() - 1));
        post(new Runnable() {
            @Override public void run() {
                layoutCards(false);
            }
        });
    }

    TaskCard focused() {
        return cards.isEmpty() ? null : cards.get(focus);
    }

    boolean isEmpty() {
        return cards.isEmpty();
    }

    /** dpadDirection: -1 for Left, +1 for Right. */
    void move(int dpadDirection) {
        int next = focus + dpadDirection * RIGHT_TO_LEFT;
        if (next < 0 || next >= cards.size()) return;
        focus = next;
        layoutCards(true);
    }

    void removeFocused() {
        removeView(cards.remove(focus));
        focus = Math.min(focus, cards.size() - 1);
        if (!cards.isEmpty()) layoutCards(true);
    }

    private void layoutCards(boolean animate) {
        for (int i = 0; i < cards.size(); i++) {
            TaskCard card = cards.get(i);
            int offset = i - focus;
            float x = RIGHT_TO_LEFT * (offset * step + Math.signum(offset) * focusGap);
            boolean isFocused = offset == 0;
            float scale = isFocused ? focusedScale : 1f;
            float cardZ = isFocused ? z + zDelta : z;
            if (animate) {
                card.animate().translationX(x).setDuration(MOVE_MS).start();
            } else {
                card.setTranslationX(x);
            }
            card.setFocusedCard(isFocused, scale, cardZ);
        }
    }
}
