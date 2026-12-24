package com.doan.studyy.features.auth.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.databinding.S01AuthVerifyPhoneFragmentBinding;
import com.doan.studyy.features.auth.data.PendingVerification;
import com.doan.studyy.features.auth.viewmodel.VerifyPhoneViewModel;

/**
 * Màn hình "Xác minh số điện thoại" — bắt buộc ngay sau khi đăng ký thành công.
 *
 * <p>Dữ liệu lấy từ {@link PendingVerification} (bộ nhớ tạm, không qua Bundle)
 * vì response đăng ký đã trả về secret TOTP. Màn hình hiện QR, nhận mã 6 số, rồi
 * đăng nhập để lấy phiên.
 *
 * <p>Nếu tiến trình bị hủy giữa chừng thì {@link PendingVerification} rỗng: khi
 * đó không còn mật khẩu để xin lại QR, nên đưa người dùng về màn đăng nhập kèm
 * thông báo thay vì để họ nhập mã vô nghĩa.
 */
public final class VerifyPhoneFragment extends AuthFragment {

    private S01AuthVerifyPhoneFragmentBinding binding;
    private VerifyPhoneViewModel viewModel;

    /** Đã tự xin secret một lần chưa (tránh gọi lại khi xoay màn hình). */
    private boolean requestedSecret;

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S01AuthVerifyPhoneFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(VerifyPhoneViewModel.class);

        NavController navController = NavHostFragment.findNavController(this);

        PendingVerification.Entry entry = PendingVerification.get();

        if (entry == null) {
            Toast.makeText(requireContext(),
                    R.string.msg_auth_verify_session_lost, Toast.LENGTH_LONG).show();
            backToLogin(navController);
            return;
        }

        binding.tvVerifyPhone.setText(
                getString(R.string.tv_auth_verify_phone_number, entry.getPhoneNumber()));

        bindQr(navController);

        binding.btnVerifyResend.setOnClickListener(v -> {
            hideError();
            viewModel.resend();
        });
        binding.btnVerifyConfirm.setOnClickListener(v -> submit(navController));

        if (savedInstanceState == null) {
            binding.otpPinView.requestFocus();
        }

        observeResend(navController);
        observeConfirm(navController);
        observeLogin(navController);
    }

    // ------------------------------------------------------------------- view

    /** Vẽ QR từ dữ liệu đăng ký. Không có secret thì xin lại từ server. */
    private void bindQr(@NonNull NavController navController) {

        PendingVerification.Entry entry = PendingVerification.get();

        if (!VerifyPhoneViewModel.hasTotp(entry)) {
            // Không có secret: người dùng vào đây từ màn đăng nhập (tài khoản
            // đăng ký từ trước), hoặc đã mất QR. Xin secret mới bằng mật khẩu
            // vừa nhập — không bắt họ bấm thêm một nút.
            binding.llVerifyQr.setVisibility(View.GONE);
            binding.btnVerifyResend.setVisibility(View.VISIBLE);

            if (entry != null && !requestedSecret) {
                requestedSecret = true;
                viewModel.resend();
            }
            return;
        }

        binding.llVerifyQr.setVisibility(View.VISIBLE);
        binding.ivVerifyQr.setContent(entry.getOtpauthUri());
        binding.tvVerifySecret.setText(formattedSecret(entry.getSecret()));
        binding.btnVerifyResend.setVisibility(View.VISIBLE);
    }

    /** Nhóm secret theo 4 ký tự để đọc và nhập tay dễ hơn. */
    @NonNull
    private static String formattedSecret(@Nullable String raw) {

        if (raw == null || raw.isEmpty()) {
            return "";
        }

        StringBuilder builder = new StringBuilder();

        for (int i = 0; i < raw.length(); i++) {
            if (i > 0 && i % 4 == 0) {
                builder.append(' ');
            }
            builder.append(raw.charAt(i));
        }

        return builder.toString();
    }

    // ---------------------------------------------------------------- actions

    private void submit(@NonNull NavController navController) {

        String code = getText(binding.otpPinView);

        if (!VerifyPhoneViewModel.isValidCode(code)) {
            showError("Vui lòng nhập đủ 6 số.");
            binding.otpPinView.requestFocus();
            return;
        }

        PendingVerification.Entry entry = PendingVerification.get();

        if (entry == null) {
            Toast.makeText(requireContext(),
                    R.string.msg_auth_verify_session_lost, Toast.LENGTH_LONG).show();
            backToLogin(navController);
            return;
        }

        hideError();
        viewModel.confirm(entry.getPhoneNumber(), code);
    }

    // --------------------------------------------------------------- observe

    private void observeResend(@NonNull NavController navController) {

        viewModel.getResendState().observe(getViewLifecycleOwner(), resource -> {

            if (resource == null || binding == null) {
                return;
            }

            binding.btnVerifyResend.setEnabled(!resource.isLoading());

            if (resource.isError()) {
                showError(resource.getErrorMessage());
                return;
            }

            if (!resource.isSuccess() || resource.getData() == null) {
                return;
            }

            viewModel.rememberNewSecret(resource.getData());
            bindQr(navController);
            Toast.makeText(requireContext(),
                    "Đã tạo mã QR mới.", Toast.LENGTH_SHORT).show();
        });
    }

    private void observeConfirm(@NonNull NavController navController) {

        viewModel.getConfirmState().observe(getViewLifecycleOwner(), resource -> {

            if (resource == null || binding == null) {
                return;
            }

            binding.btnVerifyConfirm.setEnabled(!resource.isLoading());

            if (resource.isError()) {
                showError(resource.getErrorMessage());
                binding.otpPinView.setText("");
                binding.otpPinView.requestFocus();
                return;
            }

            if (!resource.isSuccess()) {
                return;
            }

            // Xác minh xong: backend không trả token, phải đăng nhập để lấy phiên.
            if (!viewModel.loginAfterConfirm()) {
                Toast.makeText(requireContext(),
                        R.string.msg_auth_verify_session_lost, Toast.LENGTH_LONG).show();
                backToLogin(navController);
            }
        });
    }

    private void observeLogin(@NonNull NavController navController) {

        viewModel.getLoginState().observe(getViewLifecycleOwner(), resource -> {

            if (resource == null) {
                return;
            }

            if (resource.isError()) {
                // Tài khoản đã kích hoạt nhưng đăng nhập lỗi (hiếm): đưa về màn
                // đăng nhập để người dùng tự đăng nhập, thay vì giữ họ ở đây.
                Toast.makeText(requireContext(),
                        resource.getErrorMessage(), Toast.LENGTH_LONG).show();
                backToLogin(navController);
                return;
            }

            if (!resource.isSuccess()) {
                return;
            }

            PendingVerification.clear();
            goHome(navController);
        });
    }

    // ----------------------------------------------------------------- errors

    private void showError(@Nullable String message) {

        binding.tvVerifyError.setText(
                message == null || message.isEmpty()
                        ? "Xác minh thất bại. Vui lòng thử lại."
                        : message);

        binding.tvVerifyError.setVisibility(View.VISIBLE);
    }

    private void hideError() {
        binding.tvVerifyError.setVisibility(View.GONE);
    }

    // --------------------------------------------------------------- navigate

    private void goHome(@NonNull NavController navController) {

        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(R.id.auth_nav, true)
                .build();

        NavRoutes.navigate(navController, R.id.cl_home_root, options);
    }

    private void backToLogin(@NonNull NavController navController) {

        // Rời luồng xác minh thì bỏ dữ liệu tạm: mật khẩu trong
        // PendingVerification không được sống tiếp sau khi người dùng đã bỏ đi.
        PendingVerification.clear();

        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(R.id.auth_nav, false)
                .build();

        NavRoutes.navigate(navController, R.id.sv_auth_login_root, options);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
