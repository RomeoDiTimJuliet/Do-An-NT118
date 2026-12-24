package com.doan.studyy.features.flashcard.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.R;

/**
 * Bọc một hàng: vuốt từ phải sang trái để lộ nền "Xóa", vuốt từ trái sang phải
 * để lộ nền "Sửa". Thả tay qua ngưỡng thì báo listener rồi hàng tự trượt về chỗ
 * cũ (việc xóa/sửa thật do bên gọi xử lý).
 */
public final class SwipeToDeleteLayout extends FrameLayout {

    public interface OnSwipeListener {
        void onSwiped();
    }

    private final int touchSlop;
    private final View content;
    private final TextView revealDelete;
    private final TextView revealEdit;

    @Nullable
    private OnSwipeListener listener;
    @Nullable
    private OnSwipeListener editListener;
    private boolean swipeEnabled = true;
    private float downX;
    private float downY;
    private boolean dragging;

    public SwipeToDeleteLayout(
            @NonNull Context context,
            @NonNull View content,
            @NonNull CharSequence deleteLabel,
            @NonNull CharSequence editLabel
    ) {
        super(context);
        this.touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        this.content = content;

        revealDelete = makeReveal(context, deleteLabel, 0xFFE45468,
                R.drawable.bg_rectangle_14radius_pink_light, Gravity.CENTER_VERTICAL | Gravity.END);
        revealEdit = makeReveal(context, editLabel, 0xFF0E5EB7,
                R.drawable.bg_rectangle_14radius_blue_light, Gravity.CENTER_VERTICAL | Gravity.START);

        addView(revealDelete, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        addView(revealEdit, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        addView(content, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
    }

    private TextView makeReveal(
            @NonNull Context context,
            @NonNull CharSequence label,
            int color,
            int background,
            int gravity
    ) {
        int pad = Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 20f, getResources().getDisplayMetrics()));
        TextView view = new TextView(context);
        view.setText(label);
        view.setGravity(gravity);
        view.setTextColor(color);
        view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        view.setPadding(pad, 0, pad, 0);
        view.setBackgroundResource(background);
        view.setVisibility(INVISIBLE);
        view.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        return view;
    }

    /** Vuốt trái: xóa. */
    public void setOnSwipeListener(@Nullable OnSwipeListener listener) {
        this.listener = listener;
    }

    /** Vuốt phải: sửa. */
    public void setOnEditListener(@Nullable OnSwipeListener listener) {
        this.editListener = listener;
    }

    public void setSwipeEnabled(boolean enabled) {
        this.swipeEnabled = enabled;
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        if (!swipeEnabled) {
            return false;
        }
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX();
                downY = e.getY();
                dragging = false;
                break;
            case MotionEvent.ACTION_MOVE:
                float dx = e.getX() - downX;
                float dy = e.getY() - downY;
                if (Math.abs(dx) > touchSlop && Math.abs(dx) > Math.abs(dy)) {
                    dragging = true;
                    getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                }
                break;
            default:
                break;
        }
        return false;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (!dragging) {
            return false;
        }
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                float raw = e.getX() - downX;
                float shift = raw < 0 ? raw + touchSlop : raw - touchSlop;
                float clamped = Math.max(-getWidth(), Math.min(getWidth(), shift));
                content.setTranslationX(clamped);
                revealDelete.setVisibility(clamped < 0 ? VISIBLE : INVISIBLE);
                revealEdit.setVisibility(clamped > 0 ? VISIBLE : INVISIBLE);
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                boolean up = e.getActionMasked() == MotionEvent.ACTION_UP;
                float shown = content.getTranslationX();
                boolean delete = up && SwipeThresholds.shouldDelete(shown, getWidth());
                boolean edit = up && SwipeThresholds.shouldEdit(shown, getWidth());
                dragging = false;
                content.animate()
                        .translationX(0f)
                        .setDuration(150L)
                        .withEndAction(() -> {
                            revealDelete.setVisibility(INVISIBLE);
                            revealEdit.setVisibility(INVISIBLE);
                        })
                        .start();
                if (delete && listener != null) {
                    listener.onSwiped();
                } else if (edit && editListener != null) {
                    editListener.onSwiped();
                }
                return true;
            default:
                return true;
        }
    }
}
