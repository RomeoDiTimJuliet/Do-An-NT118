package com.doan.studyy.features.study.ui;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import android.widget.EditText;
import android.text.InputType;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.R;
import com.doan.studyy.core.utils.Constants;
import com.doan.studyy.databinding.S08StudyoutTimingFragmentBinding;
import com.doan.studyy.features.study.viewmodel.TimingViewModel;
import com.doan.studyy.features.notifications.data.NotificationPrefs;

/**
 * Man hinh 1/5: giai thich cach ghi nhan thoi gian.
 *
 * <p>Nut "Bắt đầu học ngoài app" tao phien {@code OUTSIDE_STUDY} o trang thai
 * {@code WAITING} (chua tinh giay nao) roi sang man hinh cho up may.
 */
public final class TimingFragment extends StudyFragment {

    /** Da hien hop thoai giai thich quyen thong bao hay chua. */
    private static final String KEY_NOTIF_ASKED = "pref_notif_permission_asked";

    private S08StudyoutTimingFragmentBinding binding;
    private TimingViewModel viewModel;

    /**
     * Xin quyen hien thong bao.
     *
     * <p>Phien hoc ngoai app chay trong mot foreground service. Tren Android
     * 13+, khong co quyen nay thi thong bao cua service bi an: nguoi dung
     * khong biet phien dang chay va khong co duong nao de dung no ngoai viec
     * mo lai app.
     *
     * <p>Xin luc vao man hinh nay chu khong luc bam nut, de hop thoai khong
     * chen ngang dung luc phien vua bat dau.
     */
    @Nullable
    private ActivityResultLauncher<String> notificationPermissionLauncher;

    public TimingFragment() {
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher = registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    // Tu choi cung khong sao: service van chay, chi an thong bao.
                    granted -> { }
            );
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S08StudyoutTimingFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(TimingViewModel.class);

        // Quan sat tu day de service theo doi duoc bat ngay khi phien vua tao
        // (nguoi dung sap che cam bien), khong phai doi sang man hinh sau.
        observeSession();

        requestNotificationPermissionIfNeeded();

        // Ghi de listener cua ScreenRegistry: van phai dieu huong sang man
        // hinh cho up may, nhung dong thoi tao phien o server.
        binding.btnStudyoutStart.setOnClickListener(v -> {
            askCheckpointMinutes();
        });

        onClick(binding.btnBack, this::exitToHome);

        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), error.getUserMessage(), Toast.LENGTH_LONG).show();
                viewModel.clearError();
            }
        });
    }

    private void askCheckpointMinutes() {
        EditText input = new EditText(requireContext());
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint("0 = tắt");
        input.setText(String.valueOf(NotificationPrefs.studyCheckpointMinutes(requireContext())));
        new AlertDialog.Builder(requireContext())
                .setTitle("Nhắc học ngoài app")
                .setMessage("Phát thông báo kèm âm thanh sau mỗi bao nhiêu phút? Nhập 0 để tắt.")
                .setView(input)
                .setPositiveButton("Bắt đầu", (dialog, which) -> {
                    String raw = input.getText().toString().trim();
                    int minutes;
                    try {
                        minutes = Integer.parseInt(raw);
                    } catch (NumberFormatException e) {
                        input.setError("Nhập số phút từ 0 đến 1440");
                        return;
                    }
                    if (minutes < 0 || minutes > 1440) {
                        input.setError("Nhập số phút từ 0 đến 1440");
                        return;
                    }
                    NotificationPrefs.setStudyCheckpointMinutes(requireContext(), minutes);
                    viewModel.startOutsideStudy();
                    goTo(R.id.cl_studyout_root);
                })
                .setNegativeButton("Huỷ", null)
                .show();
    }

    private void requestNotificationPermissionIfNeeded() {

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || notificationPermissionLauncher == null) {
            return;
        }

        if (ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED) {
            return;
        }

        // Xin quyen mot cach tuong minh: hop thoai giai thich ly do truoc, roi
        // moi den hop thoai cua he dieu hanh.
        //
        // Xin ngam (goi thang launcher) tung lam nguoi dung thay mot hop thoai
        // quyen khong ro ly do, va neu ho tu choi thi khong bao gio duoc nhac
        // lai. Chi hoi mot lan cho moi lan cai dat de khong lam phien.
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE);

        boolean asked = prefs.getBoolean(KEY_NOTIF_ASKED, false);

        if (asked) {
            // Da hoi truoc do: chi xin lai khi nguoi dung chua tu choi han.
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            return;
        }

        prefs.edit().putBoolean(KEY_NOTIF_ASKED, true).apply();

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.perm_notif_title)
                .setMessage(R.string.perm_notif_message)
                .setPositiveButton(R.string.perm_notif_grant, (dialog, which) ->
                        notificationPermissionLauncher.launch(
                                Manifest.permission.POST_NOTIFICATIONS))
                .setNegativeButton(R.string.perm_notif_skip, null)
                .show();
    }

}
