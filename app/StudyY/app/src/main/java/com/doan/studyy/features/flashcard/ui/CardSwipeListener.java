package com.doan.studyy.features.flashcard.ui;

import android.content.Context;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import androidx.annotation.NonNull;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Cu chi tren the hoc: cham nhe thi {@link View#performClick()} (lat the), keo
 * sang phai/trai qua nguong thi the bay ra va bao "da thuoc" ({@code true}) hoac
 * "chua thuoc" ({@code false}). Dung chung cho ca hai mat.
 */
final class CardSwipeListener implements View.OnTouchListener {

    private final int touchSlop;
    private final BooleanSupplier busy;
    private final Consumer<Boolean> onSwipe;
    private final Consumer<Float> onProgress;

    private float downX;
    private float downY;
    private boolean dragging;
    private boolean ignore;
    private boolean flying;

    CardSwipeListener(
            @NonNull Context context,
            @NonNull BooleanSupplier busy,
            @NonNull Consumer<Boolean> onSwipe,
            @NonNull Consumer<Float> onProgress
    ) {
        this.touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        this.busy = busy;
        this.onSwipe = onSwipe;
        this.onProgress = onProgress;
    }

    @Override
    public boolean onTouch(View v, MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getRawX();
                downY = e.getRawY();
                dragging = false;
                ignore = flying || busy.getAsBoolean();
                return true;

            case MotionEvent.ACTION_MOVE:
                if (ignore) {
                    return true;
                }
                float dx = e.getRawX() - downX;
                float dy = e.getRawY() - downY;
                if (!dragging && Math.abs(dx) > touchSlop && Math.abs(dx) > Math.abs(dy)) {
                    dragging = true;
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                }
                if (dragging) {
                    v.setTranslationX(dx);
                    v.setRotation(dx / Math.max(1, v.getWidth()) * 12f);
                    onProgress.accept(SwipeThresholds.rateProgress(dx, v.getWidth()));
                }
                return true;

            case MotionEvent.ACTION_UP:
                if (ignore) {
                    return true;
                }
                if (dragging) {
                    int direction = SwipeThresholds.rateDirection(
                            e.getRawX() - downX, v.getWidth());
                    if (direction == 0) {
                        snapBack(v);
                    } else {
                        fling(v, direction);
                    }
                } else if (Math.abs(e.getRawX() - downX) <= touchSlop
                        && Math.abs(e.getRawY() - downY) <= touchSlop) {
                    v.performClick();
                }
                dragging = false;
                return true;

            case MotionEvent.ACTION_CANCEL:
                if (dragging && !ignore) {
                    snapBack(v);
                }
                dragging = false;
                return true;

            default:
                return true;
        }
    }

    private void snapBack(@NonNull View v) {
        v.animate().translationX(0f).rotation(0f).setDuration(150L).start();
        onProgress.accept(0f);
    }

    private void fling(@NonNull View v, int direction) {
        flying = true;
        float distance = v.getRootView().getWidth();
        v.animate()
                .translationX(direction * distance)
                .rotation(direction * 20f)
                .alpha(0f)
                .setDuration(180L)
                .withEndAction(() -> {
                    v.setTranslationX(0f);
                    v.setRotation(0f);
                    v.setAlpha(1f);
                    flying = false;
                    onProgress.accept(0f);
                    onSwipe.accept(direction > 0);
                })
                .start();
    }
}
