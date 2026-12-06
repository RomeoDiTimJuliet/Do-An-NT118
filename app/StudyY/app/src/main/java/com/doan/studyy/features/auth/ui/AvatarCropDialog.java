package com.doan.studyy.features.auth.ui;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.doan.studyy.R;

/**
 * Màn cắt ảnh đại diện theo vòng tròn: kéo và chụm để chọn phần hiển thị, bấm "Cắt ảnh" để dùng,
 * "Chọn ảnh khác" để đổi ảnh, nút lùi để hủy và giữ nguyên ảnh cũ.
 */
final class AvatarCropDialog {

    interface Listener {
        void onCropped(@NonNull Bitmap square);

        void onPickAnother();
    }

    private AvatarCropDialog() {
    }

    /** Trả về dialog để nơi gọi đóng nó khi màn hình bị hủy (xoay, thoát), tránh rò cửa sổ. */
    @NonNull
    static Dialog show(@NonNull Context context, @NonNull Bitmap bitmap, @NonNull Listener listener) {
        Dialog dialog = new Dialog(context, android.R.style.Theme_Black_NoTitleBar);
        dialog.setCanceledOnTouchOutside(false);

        float density = context.getResources().getDisplayMetrics().density;
        int pad = Math.round(16 * density);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);

        FrameLayout top = new FrameLayout(context);
        TextView hint = new TextView(context);
        hint.setText(R.string.auth_avatar_crop_hint);
        hint.setTextColor(Color.WHITE);
        hint.setGravity(Gravity.CENTER);
        int backSize = Math.round(48 * density);
        hint.setPadding(backSize + pad, pad, backSize + pad, pad);
        top.addView(hint, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ImageView back = new ImageView(context);
        back.setImageResource(R.drawable.ic_chevron_left);
        back.setColorFilter(Color.WHITE);
        back.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        back.setPadding(Math.round(12 * density), Math.round(12 * density),
                Math.round(12 * density), Math.round(12 * density));
        back.setContentDescription(context.getString(R.string.auth_avatar_crop_cancel));
        FrameLayout.LayoutParams backParams = new FrameLayout.LayoutParams(
                backSize, backSize, Gravity.START | Gravity.CENTER_VERTICAL);
        backParams.setMarginStart(Math.round(4 * density));
        top.addView(back, backParams);
        root.addView(top, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        AvatarCropView cropView = new AvatarCropView(context);
        cropView.setBitmap(bitmap);
        root.addView(cropView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout bar = new LinearLayout(context);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setPadding(pad, pad, pad, Math.round(24 * density));

        Button another = button(context, R.string.auth_avatar_crop_another, false, density);
        Button apply = button(context, R.string.auth_avatar_crop_apply, true, density);
        bar.addView(another, weighted(density, false));
        bar.addView(apply, weighted(density, true));
        root.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        back.setOnClickListener(v -> dialog.dismiss());
        another.setOnClickListener(v -> {
            dialog.dismiss();
            listener.onPickAnother();
        });
        apply.setOnClickListener(v -> {
            Bitmap cropped = cropView.croppedBitmap();
            dialog.dismiss();
            if (cropped != null) {
                listener.onCropped(cropped);
            }
        });

        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        dialog.setContentView(root);
        dialog.show();
        return dialog;
    }

    @NonNull
    private static Button button(@NonNull Context context, int text, boolean primary, float density) {
        Button button = new Button(context);
        button.setText(text);
        button.setAllCaps(false);
        button.setStateListAnimator(null);
        button.setSingleLine(true);
        button.setTextSize(13f);
        button.setBackgroundResource(primary
                ? R.drawable.bg_rectangle_14radius_blue
                : R.drawable.bg_rectangle_14radius_blue_light);
        button.setTextColor(primary ? Color.WHITE : ContextCompat.getColor(context, R.color.study_blue));
        button.setMinHeight(Math.round(44 * density));
        return button;
    }

    @NonNull
    private static LinearLayout.LayoutParams weighted(float density, boolean last) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        params.setMarginEnd(last ? 0 : Math.round(8 * density));
        return params;
    }
}
