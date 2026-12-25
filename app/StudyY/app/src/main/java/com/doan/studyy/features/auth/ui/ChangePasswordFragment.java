package com.doan.studyy.features.auth.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.databinding.S01AuthChangePasswordFragmentBinding;
import com.doan.studyy.features.auth.viewmodel.ChangePasswordViewModel;

/**
 * Màn "Đổi mật khẩu" — gọi thật {@code POST /auth/password/change}.
 *
 * <p>Backend thu hồi <strong>toàn bộ phiên</strong> sau khi đổi thành công (đó là hành vi
 * đúng: mật khẩu đổi thì mọi thiết bị phải đăng nhập lại), nên ở đây chỉ việc
 * xoá back stack của auth và đưa người dùng về màn đăng nhập kèm thông báo.
 */
public final class ChangePasswordFragment extends AuthFragment {

    private S01AuthChangePasswordFragmentBinding binding;
    private ChangePasswordViewModel viewModel;

    public ChangePasswordFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S01AuthChangePasswordFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(ChangePasswordViewModel.class);

        NavController navController = NavHostFragment.findNavController(this);

        // Con mắt: đổi giữa chữ thường và dấu chấm. Ba ô độc lập nhau.
        binding.btnAuthToggleCurrentPassword.setOnClickListener(v ->
                togglePassword(
                        binding.etAuthCurrentPassword,
                        binding.btnAuthToggleCurrentPassword,
                        isPlainText(binding.etAuthCurrentPassword)
                ));

        binding.btnAuthToggleNewPassword.setOnClickListener(v ->
                togglePassword(
                        binding.etAuthNewPassword,
                        binding.btnAuthToggleNewPassword,
                        isPlainText(binding.etAuthNewPassword)
                ));

        binding.btnAuthToggleConfirmPassword.setOnClickListener(v ->
                togglePassword(
                        binding.etAuthConfirmPassword,
                        binding.btnAuthToggleConfirmPassword,
                        isPlainText(binding.etAuthConfirmPassword)
                ));

        // Tài khoản chưa có mật khẩu (tạo bằng Google): đây là lần đặt đầu tiên,
        // không có mật khẩu hiện tại để nhập nên ẩn hẳn ô đó đi thay vì để trống
        // rồi báo lỗi khó hiểu.
        observeUser();

        observeLocalError();
        observeSubmit(navController);

        binding.btnAuthSavePassword.setOnClickListener(v -> submit());

        viewModel.load();
    }

    private void observeUser() {

        viewModel.getUserLiveData().observe(getViewLifecycleOwner(), user -> {

            if (user == null) {
                return;
            }

            boolean needsCurrent = user.hasPassword();

            binding.tvAuthCurrentPasswordLabel.setVisibility(needsCurrent ? View.VISIBLE : View.GONE);
            binding.flAuthCurrentPasswordContainer.setVisibility(needsCurrent ? View.VISIBLE : View.GONE);

            // Ô mật khẩu hiện tại đã ẩn thì dồn ô mật khẩu mới lên sát phần mô tả.
            // Không làm bước này thì còn khoảng trống bằng đúng chiều cao ô vừa ẩn.
            // Chưa có mật khẩu thì không có gì để đối chiếu: yêu cầu mã TOTP.
            binding.tvAuthTotpLabel.setVisibility(needsCurrent ? View.GONE : View.VISIBLE);
            binding.etAuthTotp.setVisibility(needsCurrent ? View.GONE : View.VISIBLE);

            if (!needsCurrent) {
                moveNewPasswordLabelToSubtitle();
                binding.tvAuthTitle.setText(R.string.title_auth_set_password);
            }
        });
    }

    /**
     * Đổi ràng buộc trên của nhãn "Mật khẩu mới" từ ô mật khẩu hiện tại sang
     * phần mô tả dưới tiêu đề.
     *
     * <p>Phải sửa cả {@code topMargin}: nhãn cũ có margin nhỏ vì nằm sát ô nhập
     * phía trên, còn khi lên sát phần mô tả thì dùng margin đầu mục chuẩn.
     *
     * <p>Tính margin bằng {@link android.util.TypedValue} chứ không đọc
     * {@code R.dimen._24sdp}: các dimen đó đến từ thư viện {@code sdp}, và dự án
     * bật {@code nonTransitiveRClass} nên chúng không nằm trong {@code R} của app
     * (layout vẫn dùng được vì aapt tự phân giải).
     */
    private void moveNewPasswordLabelToSubtitle() {

        androidx.constraintlayout.widget.ConstraintLayout.LayoutParams params =
                (androidx.constraintlayout.widget.ConstraintLayout.LayoutParams)
                        binding.tvAuthNewPasswordLabel.getLayoutParams();

        if (params.topToBottom == R.id.tv_auth_subtitle) {
            return;
        }

        params.topToBottom = R.id.tv_auth_subtitle;
        params.topMargin = Math.round(android.util.TypedValue.applyDimension(
                android.util.TypedValue.COMPLEX_UNIT_DIP,
                24f,
                getResources().getDisplayMetrics()
        ));
        binding.tvAuthNewPasswordLabel.setLayoutParams(params);
    }

    private void observeLocalError() {

        viewModel.getLocalError().observe(getViewLifecycleOwner(), resId -> {

            if (resId == null) {
                binding.tvAuthPasswordError.setVisibility(View.GONE);
                return;
            }

            binding.tvAuthPasswordError.setText(resId);
            binding.tvAuthPasswordError.setVisibility(View.VISIBLE);
        });
    }

    private void observeSubmit(@NonNull NavController navController) {

        viewModel.getSubmitState().observe(getViewLifecycleOwner(), resource -> {

            if (resource == null) {
                return;
            }

            boolean busy = resource.isLoading();

            binding.btnAuthSavePassword.setEnabled(!busy);
            binding.pbAuthPassword.setVisibility(busy ? View.VISIBLE : View.GONE);

            if (resource.isSuccess()) {
                binding.tvAuthPasswordError.setVisibility(View.GONE);
                goToLogin(navController, R.string.msg_auth_change_password_success);
                return;
            }

            if (resource.isError()) {
                // Backend đã viết câu tiếng Việt cho từng trường hợp (sai mật
                // khẩu hiện tại, trùng mật khẩu cũ), hiện thẳng câu đó.
                binding.tvAuthPasswordError.setText(resource.getErrorMessage());
                binding.tvAuthPasswordError.setVisibility(View.VISIBLE);
            }
        });
    }

    /** Về màn đăng nhập và xoá sạch back stack của luồng auth. */
    private void goToLogin(@NonNull NavController navController, int messageRes) {

        Bundle args = new Bundle();
        // Khóa được khai báo trong LoginFragment để hai màn không lệch nhau.
        args.putInt(LoginFragment.ARG_MESSAGE_RES, messageRes);

        navController.navigate(R.id.sv_auth_login_root, args, NavRoutes.clearAll());
    }

    /** True khi EditText đang hiện chữ thường (mật khẩu đang được mở). */
    private static boolean isPlainText(@NonNull android.widget.EditText et) {

        int type = et.getInputType();
        int variation = type & android.text.InputType.TYPE_MASK_VARIATION;

        return variation == android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD;
    }

    /** Bấm nút lưu: gom dữ liệu và để ViewModel kiểm tra + gọi API. */
    private void submit() {

        viewModel.submit(
                getRawText(binding.etAuthCurrentPassword),
                getRawText(binding.etAuthNewPassword),
                getRawText(binding.etAuthConfirmPassword),
                getRawText(binding.etAuthTotp)
        );
    }

    /**
     * Mật khẩu <strong>không</strong> trim: khoảng trắng là ký tự hợp lệ trong mật khẩu, và
     * backend băm nguyên chuỗi. Trim ở client sẽ làm người dùng đặt mật khẩu có
     * space đầu/cuối rồi không đăng nhập lại được.
     */
    @NonNull
    private static String getRawText(@NonNull android.widget.EditText et) {
        return et.getText() == null ? "" : et.getText().toString();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}