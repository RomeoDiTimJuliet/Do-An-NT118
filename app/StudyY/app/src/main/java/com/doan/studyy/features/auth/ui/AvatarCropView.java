package com.doan.studyy.features.auth.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.features.auth.data.AvatarCropMath;

/**
 * Ảnh nằm dưới một vòng tròn cố định ở giữa: một ngón kéo ảnh, hai ngón chụm để phóng/thu.
 * Phần ngoài vòng tròn được làm tối. Ảnh không bao giờ để hở trong vòng tròn.
 */
final class AvatarCropView extends View {

    private final Paint dimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path outside = new Path();
    private final Matrix matrix = new Matrix();
    private final ScaleGestureDetector scaleDetector;

    @Nullable
    private Bitmap bitmap;
    private float circle;
    private float cx;
    private float cy;
    private float scale = 1f;
    private float left;
    private float top;

    private float lastX;
    private float lastY;
    private int activePointer = MotionEvent.INVALID_POINTER_ID;

    AvatarCropView(@NonNull Context context) {
        super(context);
        float density = getResources().getDisplayMetrics().density;

        dimPaint.setColor(0xB3000000);
        dimPaint.setStyle(Paint.Style.FILL);
        borderPaint.setColor(Color.WHITE);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(2f * density);

        scaleDetector = new ScaleGestureDetector(context,
                new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    @Override
                    public boolean onScale(@NonNull ScaleGestureDetector detector) {
                        zoomBy(detector.getScaleFactor(), detector.getFocusX(), detector.getFocusY());
                        return true;
                    }
                });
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
        float margin = 24f * getResources().getDisplayMetrics().density;
        circle = Math.max(1f, Math.min(getWidth(), getHeight()) - 2f * margin);
        cx = getWidth() / 2f;
        cy = getHeight() / 2f;

        scale = AvatarCropMath.minScale(bitmap.getWidth(), bitmap.getHeight(), circle);
        float[] origin = AvatarCropMath.centeredOffset(scale, bitmap.getWidth(), bitmap.getHeight(), cx, cy);
        left = origin[0];
        top = origin[1];

        outside.reset();
        outside.addRect(0f, 0f, getWidth(), getHeight(), Path.Direction.CW);
        outside.addCircle(cx, cy, circle / 2f, Path.Direction.CCW);
        outside.setFillType(Path.FillType.EVEN_ODD);
    }

    private void zoomBy(float factor, float focusX, float focusY) {
        if (bitmap == null) {
            return;
        }
        float next = AvatarCropMath.clampScale(
                scale * factor, bitmap.getWidth(), bitmap.getHeight(), circle);
        float[] moved = AvatarCropMath.zoomAround(left, top, scale, next, focusX, focusY);
        scale = next;
        applyOffset(moved[0], moved[1]);
    }

    private void applyOffset(float newLeft, float newTop) {
        if (bitmap == null) {
            return;
        }
        float[] fixed = AvatarCropMath.clampOffset(
                newLeft, newTop, scale, bitmap.getWidth(), bitmap.getHeight(), cx, cy, circle);
        left = fixed[0];
        top = fixed[1];
        invalidate();
    }

    /** Hình vuông ngay dưới vòng tròn; null khi chưa có ảnh. */
    @Nullable
    Bitmap croppedBitmap() {
        if (bitmap == null || circle <= 0f) {
            return null;
        }
        int[] rect = AvatarCropMath.cropRect(left, top, scale, cx, cy, circle,
                bitmap.getWidth(), bitmap.getHeight());
        try {
            return Bitmap.createBitmap(bitmap, rect[0], rect[1], rect[2], rect[2]);
        } catch (OutOfMemoryError e) {
            return null;
        }
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        if (bitmap == null) {
            return;
        }
        matrix.reset();
        matrix.postScale(scale, scale);
        matrix.postTranslate(left, top);
        canvas.drawBitmap(bitmap, matrix, bitmapPaint);

        canvas.drawPath(outside, dimPaint);
        canvas.drawCircle(cx, cy, circle / 2f, borderPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        scaleDetector.onTouchEvent(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                activePointer = e.getPointerId(0);
                lastX = e.getX();
                lastY = e.getY();
                return true;
            case MotionEvent.ACTION_POINTER_UP: {
                // Nhấc một ngón: tiếp tục kéo bằng ngón còn lại, không để ảnh nhảy.
                int index = e.getActionIndex();
                if (e.getPointerId(index) == activePointer) {
                    int next = index == 0 ? 1 : 0;
                    activePointer = e.getPointerId(next);
                    lastX = e.getX(next);
                    lastY = e.getY(next);
                }
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                int index = e.findPointerIndex(activePointer);
                if (index < 0) {
                    return true;
                }
                float x = e.getX(index);
                float y = e.getY(index);
                // Đang chụm hai ngón thì để bộ nhận cử chỉ lo phần phóng, tránh vừa kéo vừa nhảy.
                if (!scaleDetector.isInProgress()) {
                    applyOffset(left + (x - lastX), top + (y - lastY));
                }
                lastX = x;
                lastY = y;
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                activePointer = MotionEvent.INVALID_POINTER_ID;
                return true;
            default:
                return true;
        }
    }
}
