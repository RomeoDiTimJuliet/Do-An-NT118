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
 * Man hinh "Xac minh so dien thoai" — bat buoc ngay sau khi dang ky thanh cong.
 *
 * <p>Du lieu lay tu {@link PendingVerification} (bo nho tam, khong qua Bundle)
 * vi response dang ky da tra ve secret TOTP. Man hinh hien QR, nhan ma 6 so, roi
 * dang nhap de lay phien.
 *
 * <p>Neu tien trinh bi huy giua chung thi {@link PendingVerification} rong: khi
 * do khong con mat khau de xin lai QR, nen dua nguoi dung ve man dang nhap kem
 * thong bao thay vi de ho nhap ma vo nghia.
 */
public final class VerifyPhoneFragment extends AuthFragment {

    private S01AuthVerifyPhoneFragmentBinding binding;
    private VerifyPhoneViewModel viewModel;

    /** Da tu xin secret mot lan chua (tranh goi lai khi xoay man hinh). */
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

        binding.btnAuthBack.setOnClickListener(v -> backToLogin(navController));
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

    /** Ve QR tu du lieu dang ky. Khong co secret thi xin lai tu server. */
    private void bindQr(@NonNull NavController navController) {

        PendingVerification.Entry entry = PendingVerification.get();

        if (!VerifyPhoneViewModel.hasTotp(entry)) {
            // Khong co secret: nguoi dung vao day tu man dang nhap (tai khoan
            // dang ky tu truoc), hoac da mat QR. Xin secret moi bang mat khau
            // vua nhap — khong bat ho bam them mot nut.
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

    /** Nhom secret theo 4 ky tu de doc va nhap tay de hon. */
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

            // Xac minh xong: backend khong tra token, phai dang nhap de lay phien.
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
                // Tai khoan da kich hoat nhung dang nhap loi (hiem): dua ve man
                // dang nhap de nguoi dung tu dang nhap, thay vi giu ho o day.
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

        // Roi luong xac minh thi bo du lieu tam: mat khau trong
        // PendingVerification khong duoc song tiep sau khi nguoi dung da bo di.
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
