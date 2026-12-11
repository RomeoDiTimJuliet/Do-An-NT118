package com.doan.studyy.features.notifications.ui;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.utils.Constants;
import com.doan.studyy.databinding.S13NotificationsSettingsFragmentBinding;
import com.doan.studyy.features.notifications.data.NotificationPrefs;
import com.doan.studyy.features.notifications.tracking.StudyDnd;

/** Màn "Cài đặt thông báo": bấm từng thẻ để bật/tắt, lưu trên máy. */
public final class NotificationsSettingsFragment extends BaseScreenFragment {

    /** Khóa lưu của từng loại; nơi phát thông báo đọc cùng khóa này (xem {@link NotificationPrefs}). */
    public static final String KEY_GROUP_MESSAGES = NotificationPrefs.KEY_GROUP_MESSAGES;
    public static final String KEY_CALLS = NotificationPrefs.KEY_CALLS;
    public static final String KEY_SCHEDULE = NotificationPrefs.KEY_SCHEDULE;
    public static final String KEY_FLASHCARD = NotificationPrefs.KEY_FLASHCARD;

    private S13NotificationsSettingsFragmentBinding binding;

    @Nullable
    private ActivityResultLauncher<String> notificationPermissionLauncher;

    public NotificationsSettingsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S13NotificationsSettingsFragmentBinding.bind(view);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher = registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    granted -> showStudyCheckpoint());
        }
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE);

        bind(prefs, binding.btnNotificationsGroupMessages,
                binding.tvNotificationsGroupMessagesStatus, KEY_GROUP_MESSAGES);
        bind(prefs, binding.btnNotificationsCalls,
                binding.tvNotificationsCallsStatus, KEY_CALLS);
        bind(prefs, binding.btnNotificationsSchedule,
                binding.tvNotificationsScheduleStatus, KEY_SCHEDULE);
        bind(prefs, binding.btnNotificationsFlashcard,
                binding.tvNotificationsFlashcardStatus, KEY_FLASHCARD);
        binding.btnNotificationsStudyCheckpoint.setOnClickListener(v -> editStudyCheckpoint());
        showStudyCheckpoint();

        binding.llNotificationsDndBanner.setOnClickListener(v -> {
            Context context = requireContext();
            boolean next = !NotificationPrefs.isDndWhenStudying(context);
            NotificationPrefs.setDndWhenStudying(context, next);
            // Bật mà chưa có quyền hệ thống thì dẫn tới màn cấp quyền; vẫn chặn được thông báo của app.
            if (next && !StudyDnd.hasPolicyAccess(context)) {
                StudyDnd.openPolicyAccessSettings(context);
            }
            showDnd();
        });
        showDnd();
    }

    @Override
    public void onResume() {
        super.onResume();
        // Quay lại từ màn cấp quyền của hệ thống.
        if (binding != null) {
            showDnd();
        }
    }

    private void showDnd() {
        Context context = requireContext();
        TextView status = binding.tvNotificationsDndStatus;
        if (!NotificationPrefs.isDndWhenStudying(context)) {
            status.setText(R.string.tv_notifications_status_off);
            status.setTextColor(0xFF5F6B84);
        } else if (StudyDnd.hasPolicyAccess(context)) {
            status.setText(R.string.tv_notifications_dnd_on_full);
            status.setTextColor(0xFF0A8569);
        } else {
            status.setText(R.string.tv_notifications_dnd_on_no_access);
            status.setTextColor(0xFF986016);
        }
    }

    private void showStudyCheckpoint() {
        if (binding == null || !isAdded()) {
            return;
        }
        Context context = requireContext();
        int minutes = NotificationPrefs.studyCheckpointMinutes(context);
        if (minutes <= 0) {
            binding.tvNotificationsStudyCheckpointStatus.setText("Đang tắt");
            binding.tvNotificationsStudyCheckpointStatus.setTextColor(0xFF5F6B84);
            return;
        }
        String sound = NotificationPrefs.studyCheckpointSound(context) ? " · Có âm thanh" : " · Im lặng";
        String permission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED ? " · Chưa cấp quyền" : "";
        binding.tvNotificationsStudyCheckpointStatus.setText(
                "Mỗi " + minutes + " phút" + sound + permission);
        binding.tvNotificationsStudyCheckpointStatus.setTextColor(
                permission.isEmpty() ? 0xFF0A8569 : 0xFF986016);
    }

    private void editStudyCheckpoint() {
        if (!isAdded()) {
            return;
        }
        Context context = requireContext();
        EditText minutesInput = new EditText(context);
        minutesInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        minutesInput.setHint("0 = tắt");
        int current = NotificationPrefs.studyCheckpointMinutes(context);
        minutesInput.setText(current <= 0 ? "" : String.valueOf(current));

        CheckBox sound = new CheckBox(context);
        sound.setText("Phát âm thanh thông báo");
        sound.setChecked(NotificationPrefs.studyCheckpointSound(context));

        LinearLayout form = new LinearLayout(context);
        form.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (20 * getResources().getDisplayMetrics().density);
        form.setPadding(padding, 0, padding, 0);
        form.addView(minutesInput);
        form.addView(sound);

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle("Nhắc học ngoài app")
                .setMessage("Nhập số phút giữa mỗi lần nhắc. Nhập 0 để tắt.")
                .setView(form)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Lưu", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    int minutes;
                    try {
                        minutes = Integer.parseInt(minutesInput.getText().toString().trim());
                    } catch (NumberFormatException e) {
                        minutes = -1;
                    }
                    if (minutes < 0 || minutes > 1440) {
                        minutesInput.setError("Nhập số phút từ 0 đến 1440");
                        return;
                    }
                    NotificationPrefs.setStudyCheckpointMinutes(context, minutes);
                    NotificationPrefs.setStudyCheckpointSound(context, sound.isChecked());
                    showStudyCheckpoint();
                    if (minutes > 0) {
                        requestNotificationPermission();
                    }
                    dialog.dismiss();
                }));
        dialog.show();
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || notificationPermissionLauncher == null
                || !isAdded()) {
            return;
        }
        Context context = requireContext();
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    private void bind(@NonNull SharedPreferences prefs, @NonNull View card,
                      @NonNull TextView status, @NonNull String key) {
        show(status, prefs.getBoolean(key, true));
        card.setOnClickListener(v -> {
            boolean next = !prefs.getBoolean(key, true);
            prefs.edit().putBoolean(key, next).apply();
            show(status, next);
        });
    }

    private void show(@NonNull TextView status, boolean on) {
        status.setText(on ? R.string.tv_notifications_status_on : R.string.tv_notifications_status_off);
        status.setTextColor(on ? 0xFF0A8569 : 0xFF5F6B84);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
