package com.doan.studyy.features.study.ui;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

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

/**
 * Màn hình 1/5: giải thích cách ghi nhận thời gian.
 *
 * <p>Nút "Bắt đầu học ngoài app" tạo phiên {@code OUTSIDE_STUDY} ở trạng thái
 * {@code WAITING} (chưa tính giây nào) rồi sang màn hình chờ úp máy.
 */
public final class TimingFragment extends StudyFragment {

    /** Đã hiện hộp thoại giải thích quyền thông báo hay chưa. */
    private static final String KEY_NOTIF_ASKED = "pref_notif_permission_asked";

    private S08StudyoutTimingFragmentBinding binding;
    private TimingViewModel viewModel;

    /**
     * Xin quyền hiện thông báo.
     *
     * <p>Phiên học ngoài app chạy trong một foreground service. Trên Android
     * 13+, không có quyền này thì thông báo của service bị ẩn: người dùng
     * không biết phiên đang chạy và không có đường nào để dừng nó ngoài việc
     * mở lại app.
     *
     * <p>Xin lúc vào màn hình này chứ không lúc bấm nút, để hộp thoại không
     * chen ngang đúng lúc phiên vừa bắt đầu.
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
                    // Từ chối cũng không sao: service vẫn chạy, chỉ ẩn thông báo.
                    granted -> { }
            );
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S08StudyoutTimingFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(TimingViewModel.class);

        // Quan sát từ đây để service theo dõi được bật ngay khi phiên vừa tạo
        // (người dùng sắp che cảm biến), không phải đợi sang màn hình sau.
        observeSession();

        requestNotificationPermissionIfNeeded();

        // Ghi đè listener của ScreenRegistry: vẫn phải điều hướng sang màn
        // hình chờ úp máy, nhưng đồng thời tạo phiên ở server.
        binding.btnStudyoutStart.setOnClickListener(v -> {
            viewModel.startOutsideStudy();
            goTo(R.id.cl_studyout_root);
        });

        onClick(binding.btnBack, this::exitToHome);

        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), error.getUserMessage(), Toast.LENGTH_LONG).show();
                viewModel.clearError();
            }
        });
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

        // Xin quyền một cách tường minh: hộp thoại giải thích lý do trước, rồi
        // mới đến hộp thoại của hệ điều hành.
        //
        // Xin ngầm (gọi thẳng launcher) từng làm người dùng thấy một hộp thoại
        // quyền không rõ lý do, và nếu họ từ chối thì không bao giờ được nhắc
        // lại. Chỉ hỏi một lần cho mỗi lần cài đặt để không làm phiền.
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE);

        boolean asked = prefs.getBoolean(KEY_NOTIF_ASKED, false);

        if (asked) {
            // Đã hỏi trước đó: chỉ xin lại khi người dùng chưa từ chối hẳn.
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
