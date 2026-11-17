package com.doan.studyy.features.flashcard.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Hien mot anh vua khung man hinh va mot khung cat keo duoc: keo ben trong de
 * di chuyen, keo bon goc de doi kich thuoc.
 */
final class CropImageView extends View {

    private static final int NONE = 0;
    private static final int MOVE = 1;
    private static final int TOP_LEFT = 2;
    private static final int TOP_RIGHT = 3;
    private static final int BOTTOM_LEFT = 4;
    private static final int BOTTOM_RIGHT = 5;

    private final Paint dimPaint = new Paint();
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint handlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF imageRect = new RectF();
    private final RectF crop = new RectF();
    private final float handleRadius;
    private final float minSize;

    @Nullable
    private Bitmap bitmap;
    private int drag = NONE;
    private float lastX;
    private float lastY;

    CropImageView(@NonNull Context context) {
        super(context);
        float density = getResources().getDisplayMetrics().density;
        handleRadius = 14f * density;
        minSize = 56f * density;

        dimPaint.setColor(0x99000000);
        borderPaint.setColor(Color.WHITE);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(2f * density);
        gridPaint.setColor(0x66FFFFFF);
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(1f * density);
        handlePaint.setColor(Color.WHITE);
    }

    void setBitmap(@NonNull Bitmap value) {
        bitmap = value;
        layoutImage();
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        layoutImage();
    }

    private void layoutImage() {
        if (bitmap == null || getWidth() == 0 || getHeight() == 0) {
            return;
        }
        float scale = Math.min(
                (float) getWidth() / bitmap.getWidth(), (float) getHeight() / bitmap.getHeight());
        float w = bitmap.getWidth() * scale;
        float h = bitmap.getHeight() * scale;
        float left = (getWidth() - w) / 2f;
        float top = (getHeight() - h) / 2f;
        imageRect.set(left, top, left + w, top + h);
        crop.set(imageRect);
    }

    /** Phan anh nam trong khung cat; null khi chua co anh. */
    @Nullable
    Bitmap croppedBitmap() {
        if (bitmap == null || imageRect.width() <= 0f) {
            return null;
        }
        float scale = bitmap.getWidth() / imageRect.width();
        int x = Math.max(0, Math.round((crop.left - imageRect.left) * scale));
        int y = Math.max(0, Math.round((crop.top - imageRect.top) * scale));
        int w = Math.min(bitmap.getWidth() - x, Math.max(1, Math.round(crop.width() * scale)));
        int h = Math.min(bitmap.getHeight() - y, Math.max(1, Math.round(crop.height() * scale)));
        return Bitmap.createBitmap(bitmap, x, y, w, h);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        if (bitmap == null) {
            return;
        }
        canvas.drawBitmap(bitmap, null, imageRect, null);

        canvas.drawRect(imageRect.left, imageRect.top, imageRect.right, crop.top, dimPaint);
        canvas.drawRect(imageRect.left, crop.bottom, imageRect.right, imageRect.bottom, dimPaint);
        canvas.drawRect(imageRect.left, crop.top, crop.left, crop.bottom, dimPaint);
        canvas.drawRect(crop.right, crop.top, imageRect.right, crop.bottom, dimPaint);

        float thirdW = crop.width() / 3f;
        float thirdH = crop.height() / 3f;
        for (int i = 1; i <= 2; i++) {
            canvas.drawLine(crop.left + thirdW * i, crop.top, crop.left + thirdW * i, crop.bottom, gridPaint);
            canvas.drawLine(crop.left, crop.top + thirdH * i, crop.right, crop.top + thirdH * i, gridPaint);
        }
        canvas.drawRect(crop, borderPaint);

        float r = handleRadius * 0.5f;
        canvas.drawCircle(crop.left, crop.top, r, handlePaint);
        canvas.drawCircle(crop.right, crop.top, r, handlePaint);
        canvas.drawCircle(crop.left, crop.bottom, r, handlePaint);
        canvas.drawCircle(crop.right, crop.bottom, r, handlePaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                drag = hit(e.getX(), e.getY());
                lastX = e.getX();
                lastY = e.getY();
                if (drag != NONE) {
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                return drag != NONE;
            case MotionEvent.ACTION_MOVE:
                if (drag == NONE) {
                    return false;
                }
                applyDrag(e.getX() - lastX, e.getY() - lastY);
                lastX = e.getX();
                lastY = e.getY();
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                drag = NONE;
                return true;
            default:
                return true;
        }
    }

    private int hit(float x, float y) {
        if (near(x, y, crop.left, crop.top)) {
            return TOP_LEFT;
        }
        if (near(x, y, crop.right, crop.top)) {
            return TOP_RIGHT;
        }
        if (near(x, y, crop.left, crop.bottom)) {
            return BOTTOM_LEFT;
        }
        if (near(x, y, crop.right, crop.bottom)) {
            return BOTTOM_RIGHT;
        }
        return crop.contains(x, y) ? MOVE : NONE;
    }

    private boolean near(float x, float y, float cx, float cy) {
        return Math.abs(x - cx) <= handleRadius * 1.5f && Math.abs(y - cy) <= handleRadius * 1.5f;
    }

    private void applyDrag(float dx, float dy) {
        float minW = Math.min(minSize, imageRect.width());
        float minH = Math.min(minSize, imageRect.height());
        switch (drag) {
            case MOVE: {
                float moveX = Math.max(imageRect.left - crop.left, Math.min(imageRect.right - crop.right, dx));
                float moveY = Math.max(imageRect.top - crop.top, Math.min(imageRect.bottom - crop.bottom, dy));
                crop.offset(moveX, moveY);
                break;
            }
            case TOP_LEFT:
                crop.left = clamp(crop.left + dx, imageRect.left, crop.right - minW);
                crop.top = clamp(crop.top + dy, imageRect.top, crop.bottom - minH);
                break;
            case TOP_RIGHT:
                crop.right = clamp(crop.right + dx, crop.left + minW, imageRect.right);
                crop.top = clamp(crop.top + dy, imageRect.top, crop.bottom - minH);
                break;
            case BOTTOM_LEFT:
                crop.left = clamp(crop.left + dx, imageRect.left, crop.right - minW);
                crop.bottom = clamp(crop.bottom + dy, crop.top + minH, imageRect.bottom);
                break;
            case BOTTOM_RIGHT:
                crop.right = clamp(crop.right + dx, crop.left + minW, imageRect.right);
                crop.bottom = clamp(crop.bottom + dy, crop.top + minH, imageRect.bottom);
                break;
            default:
                break;
        }
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
