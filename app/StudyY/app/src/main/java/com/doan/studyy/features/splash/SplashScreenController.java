package com.doan.studyy.features.splash;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.WindowInsetsControllerCompat;

import com.doan.studyy.R;

/**
 * Controller responsible for splash screen UI presentation,
 * multi-component logo animations with a clean white theme,
 * system bars appearance, and smooth dismissal.
 */
public class SplashScreenController {

    // Slightly slower display duration (~2.3s) so the animation is clearly visible & graceful
    private static final long DEFAULT_SPLASH_DURATION_MS = 2300L;

    private final AppCompatActivity activity;
    private final Handler splashHandler = new Handler(Looper.getMainLooper());
    private Runnable dismissRunnable;

    private View splashLayout;
    private View mainView;
    private Insets cachedSystemBars;
    private boolean isDismissed = false;

    public SplashScreenController(AppCompatActivity activity) {
        this.activity = activity;
    }

    /**
     * Initializes the splash screen overlay, binds views, and triggers entrance animations.
     * If the activity is being recreated (savedInstanceState != null), the splash screen is skipped.
     */
    public void setup(Bundle savedInstanceState) {
        splashLayout = activity.findViewById(R.id.splash_layout);
        mainView = activity.findViewById(R.id.main);

        // If recreated (e.g. device rotation), do not replay splash
        if (savedInstanceState != null) {
            if (splashLayout != null) {
                splashLayout.setVisibility(View.GONE);
            }
            isDismissed = true;
            return;
        }

        if (splashLayout == null) {
            return;
        }

        // Khong an thanh dieu huong o day nua.
        //
        // Splash la mot lop phu nen trang duc phu toan man hinh (xem
        // view_splash_screen.xml: background white, clickable, focusable), nen no
        // da che thanh dieu huong trong luc hien. Truoc day doan code duoi an thanh
        // dieu huong roi dismiss() khong bat lai, khien no bien mat vinh vien.
        //
        // Trang thai hien/an gio do ScreenNavigator quan ly theo man hinh dang mo.

        // Status bar & Navigation bar: dark icons on clean white splash background
        WindowInsetsControllerCompat controller = new WindowInsetsControllerCompat(activity.getWindow(), activity.getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(true);
        controller.setAppearanceLightNavigationBars(true);

        splashLayout.setVisibility(View.VISIBLE);

        // Allow user to tap anywhere to skip immediately
        splashLayout.setOnClickListener(v -> dismiss(true));

        // Start animating logo components
        animateLogoComponents();

        // Schedule auto dismissal (~2.3s, slightly slower & graceful)
        dismissRunnable = () -> dismiss(false);
        splashHandler.postDelayed(dismissRunnable, DEFAULT_SPLASH_DURATION_MS);
    }

    /**
     * Handles window insets. While the splash screen is visible, allows the white background
     * to bleed edge-to-edge while keeping inner content properly padded.
     */
    public void onApplyWindowInsets(Insets systemBars) {
        this.cachedSystemBars = systemBars;
        if (!isDismissed && splashLayout != null && splashLayout.getVisibility() == View.VISIBLE) {
            if (mainView != null) {
                mainView.setPadding(0, 0, 0, 0);
            }
            splashLayout.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
        }
    }

    /**
     * Choreographs the entrance and breathing animations of the StudyY logo components:
     * 1. Central royal blue & cyan 'Y' core rising from below
     * 2. Pastel blue outer wings/pages unfolding with spring overshoot
     * 3. Navy graduation mortarboard cap dropping and rotating into place with bounce
     * 4. Brand title & tagline fading and sliding up
     * 5. Subtle idle breathing micro-interaction
     */
    private void animateLogoComponents() {
        if (splashLayout == null) return;

        View logoContainer = splashLayout.findViewById(R.id.splash_logo_container);
        ImageView ivWings = splashLayout.findViewById(R.id.iv_splash_wings);
        ImageView ivCore = splashLayout.findViewById(R.id.iv_splash_core);
        ImageView ivCap = splashLayout.findViewById(R.id.iv_splash_cap);
        TextView tvTitle = splashLayout.findViewById(R.id.tv_splash_title);
        TextView tvTagline = splashLayout.findViewById(R.id.tv_splash_tagline);
        View bottomContainer = splashLayout.findViewById(R.id.splash_bottom_container);

        float density = activity.getResources().getDisplayMetrics().density;

        // 1. Initial component transformations
        if (ivCore != null) {
            ivCore.setAlpha(0f);
            ivCore.setTranslationY(40f * density);
            ivCore.setScaleX(0.8f);
            ivCore.setScaleY(0.8f);
        }
        if (ivWings != null) {
            ivWings.setAlpha(0f);
            ivWings.setScaleX(0.35f);
            ivWings.setScaleY(0.35f);
        }
        if (ivCap != null) {
            ivCap.setAlpha(0f);
            ivCap.setTranslationY(-45f * density);
            ivCap.setRotation(-14f);
            ivCap.setScaleX(0.8f);
            ivCap.setScaleY(0.8f);
        }
        if (tvTitle != null) {
            tvTitle.setAlpha(0f);
            tvTitle.setTranslationY(22f * density);
        }
        if (tvTagline != null) {
            tvTagline.setAlpha(0f);
            tvTagline.setTranslationY(18f * density);
        }
        if (bottomContainer != null) {
            bottomContainer.setAlpha(0f);
        }

        // 2. Central 'Y' core emblem rising up (delay 100ms, duration 750ms)
        if (ivCore != null) {
            ivCore.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(750)
                    .setStartDelay(100)
                    .setInterpolator(new DecelerateInterpolator(1.6f))
                    .start();
        }

        // 3. Outer wings/pages unfold outward (delay 260ms, duration 800ms with overshoot)
        if (ivWings != null) {
            ivWings.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(800)
                    .setStartDelay(260)
                    .setInterpolator(new OvershootInterpolator(1.4f))
                    .start();
        }

        // 4. Graduation cap drops into place with bounce (delay 380ms, duration 750ms)
        if (ivCap != null) {
            ivCap.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .rotation(0f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(750)
                    .setStartDelay(380)
                    .setInterpolator(new OvershootInterpolator(1.7f))
                    .start();
        }

        // 5. Title "StudyY" entrance (delay 600ms, duration 600ms)
        if (tvTitle != null) {
            tvTitle.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(600)
                    .setStartDelay(600)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        }

        // 6. Tagline entrance (delay 750ms, duration 600ms)
        if (tvTagline != null) {
            tvTagline.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(600)
                    .setStartDelay(750)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        }

        // 7. Bottom progress indicator (delay 900ms, duration 500ms)
        if (bottomContainer != null) {
            bottomContainer.animate()
                    .alpha(1f)
                    .setDuration(500)
                    .setStartDelay(900)
                    .start();
        }

        // 8. Subtle idle breathing micro-interaction (starts at 1250ms)
        if (logoContainer != null) {
            splashHandler.postDelayed(() -> {
                if (!isDismissed && logoContainer.isAttachedToWindow()) {
                    logoContainer.animate()
                            .scaleX(1.04f)
                            .scaleY(1.04f)
                            .setDuration(400)
                            .setInterpolator(new AccelerateDecelerateInterpolator())
                            .withEndAction(() -> {
                                if (!isDismissed) {
                                    logoContainer.animate()
                                            .scaleX(1.0f)
                                            .scaleY(1.0f)
                                            .setDuration(400)
                                            .setInterpolator(new AccelerateDecelerateInterpolator())
                                            .start();
                                }
                            })
                            .start();
                }
            }, 1250);
        }
    }

    /**
     * Smoothly dismisses the splash screen and transitions to the main app layout.
     *
     * @param fast true if triggered by user tap to dismiss immediately.
     */
    public void dismiss(boolean fast) {
        if (isDismissed || splashLayout == null) {
            return;
        }
        isDismissed = true;

        if (dismissRunnable != null) {
            splashHandler.removeCallbacks(dismissRunnable);
        }

        long duration = fast ? 200L : 380L;

        // Ensure light status & navigation bars remain active
        WindowInsetsControllerCompat controller = new WindowInsetsControllerCompat(activity.getWindow(), activity.getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(true);
        controller.setAppearanceLightNavigationBars(true);

        // Restore root padding for the app
        if (mainView != null && cachedSystemBars != null) {
            mainView.setPadding(cachedSystemBars.left, cachedSystemBars.top, cachedSystemBars.right, cachedSystemBars.bottom);
        }

        splashLayout.animate()
                .alpha(0f)
                .scaleX(1.03f)
                .scaleY(1.03f)
                .setDuration(duration)
                .setInterpolator(new AccelerateInterpolator())
                .withEndAction(() -> {
                    splashLayout.setVisibility(View.GONE);
                })
                .start();
    }

    /**
     * Cleans up handler callbacks to prevent any memory leaks.
     */
    public void destroy() {
        splashHandler.removeCallbacksAndMessages(null);
    }
}
