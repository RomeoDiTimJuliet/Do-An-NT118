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
import com.doan.studyy.core.utils.ValidationUtils;
import com.doan.studyy.databinding.S01AuthGoogleOnboardingFragmentBinding;
import com.doan.studyy.data.model.GoogleLoginResult;
import com.doan.studyy.data.model.GooglePhoneLinkResult;
import com.doan.studyy.data.model.TotpSetup;
import com.doan.studyy.features.auth.viewmodel.GoogleOnboardingViewModel;

/**
 * Hoan tat tai khoan Google moi: gan so dien thoai roi kich hoat TOTP.
 *
 * <p>Man hinh dung chung cho hai buoc, an/hien hai nhom view theo
 * {@link GoogleOnboardingViewModel.Step}. Nhan {@code idToken} tu Bundle (do
 * {@code LoginFragment} truyen sang) de khong phai mo bang chon tai khoan lan
 * nua — nguoi dung vua chon xong.
 */
public final class GoogleOnboardingFragment extends AuthFragment {

    /** Khoa Bundle chua Google ID token, do LoginFragment truyen sang. */
    public static final String ARG_ID_TOKEN = "arg_google_id_token";

    private S01AuthGoogleOnboardingFragmentBinding binding;
    private GoogleOnboardingViewModel viewModel;

    public GoogleOnboardingFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S01AuthGoogleOnboardingFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(GoogleOnboardingViewModel.class);

        NavController navController = NavHostFragment.findNavController(this);

        observeStep(navController);
        observeLogin();
        observePhone();
        observeConfirm(navController);

        binding.btnGooglePhoneContinue.setOnClickListener(v -> submitPhone());

        binding.btnGoogleTotpConfirm.setOnClickListener(v -> submitTotpCode());

        // Chi goi buoc 1 mot lan. Xoay man hinh se tao lai Fragment nhung
        // ViewModel con giu state, nen khong goi lai (tranh ton them mot lan
        // xac minh token va co the lam hong linkToken dang dung).
        if (savedInstanceState == null && viewModel.getStep().getValue()
                == GoogleOnboardingViewModel.Step.LOADING) {

            String idToken = getArguments() == null
                    ? null
                    : getArguments().getString(ARG_ID_TOKEN);

            if (idToken == null || idToken.isEmpty()) {
                Toast.makeText(requireContext(),
                        "Phiên đăng nhập Google đã hết. Vui lòng thử lại.",
                        Toast.LENGTH_LONG).show();
                backToLogin(navController);
                return;
            }

            viewModel.loginWithGoogle(idToken);
        }
    }

    // ------------------------------------------------------------------ view

    private void observeStep(@NonNull NavController navController) {

        viewModel.getStep().observe(getViewLifecycleOwner(), step -> {

            if (step == null || binding == null) {
                return;
            }

            binding.llGoogleOnboardingPhone.setVisibility(
                    step == GoogleOnboardingViewModel.Step.PHONE ? View.VISIBLE : View.GONE);

            binding.llGoogleOnboardingTotp.setVisibility(
                    step == GoogleOnboardingViewModel.Step.TOTP ? View.VISIBLE : View.GONE);

            binding.pbGoogleOnboarding.setVisibility(
                    step == GoogleOnboardingViewModel.Step.LOADING ? View.VISIBLE : View.GONE);

            if (step == GoogleOnboardingViewModel.Step.DONE) {
                goHome(navController);
            }
        });
    }

    private void observeLogin() {

        viewModel.getLoginState().observe(getViewLifecycleOwner(), resource -> {

            if (resource == null) {
                return;
            }

            if (resource.isError()) {
                showError(resource.getErrorMessage());
                return;
            }

            if (!resource.isSuccess() || resource.getData() == null) {
                return;
            }

            GoogleLoginResult result = resource.getData();

            bindAccount(
                    result.getAccount() == null ? null : result.getAccount().getFullName(),
                    result.getAccount() == null ? null : result.getAccount().getEmail()
            );

            viewModel.applyLoginResult(result);

            // Tai khoan da co SDT nhung chua TOTP: khong con QR nao duoc luu,
            // phai xin lai tu server.
            if (result.needsTotpConfirm()) {
                viewModel.resumeTotp();
            }
        });
    }

    private void observePhone() {

        viewModel.getPhoneState().observe(getViewLifecycleOwner(), resource -> {

            if (resource == null) {
                return;
            }

            if (resource.isError()) {
                showError(resource.getErrorMessage());
                return;
            }

            if (!resource.isSuccess() || resource.getData() == null) {
                return;
            }

            GooglePhoneLinkResult result = resource.getData();

            bindTotp(result.getTotp());

            viewModel.showTotpStep();
        });
    }

    private void observeConfirm(@NonNull NavController navController) {

        viewModel.getConfirmState().observe(getViewLifecycleOwner(), resource -> {

            if (resource == null) {
                return;
            }

            if (resource.isError()) {
                showTotpError(resource.getErrorMessage());
                return;
            }

            if (resource.isSuccess()) {
                viewModel.markDone();
            }
        });
    }

    private void bindAccount(@Nullable String fullName, @Nullable String email) {

        binding.tvGoogleOnboardingName.setText(
                fullName == null || fullName.trim().isEmpty() ? "Tài khoản Google" : fullName);

        binding.tvGoogleOnboardingEmail.setText(email == null ? "" : email);
    }

    private void bindTotp(@Nullable TotpSetup totp) {

        if (totp == null) {
            return;
        }

        binding.ivGoogleTotpQr.setContent(totp.getOtpauthUri());

        // Hien secret de nhap tay khi camera khong quet duoc. Nhom 4 ky tu cho
        // de doc.
        binding.tvGoogleTotpSecret.setText(totp.getFormattedSecret());
    }

    // --------------------------------------------------------------- actions

    private void submitPhone() {

        String phone = getText(binding.etGooglePhone);

        if (!ValidationUtils.isValidVietnamesePhoneNumber(phone)) {
            showPhoneError("Số điện thoại không hợp lệ.");
            return;
        }

        hidePhoneError();

        // Backend tu lay ten tu Google; de null de khong ghi de.
        viewModel.linkPhone(phone, null, null);
    }

    private void submitTotpCode() {

        String code = getText(binding.etGoogleTotpCode);

        if (code.length() != 6) {
            showTotpError("Mã xác thực gồm 6 chữ số.");
            return;
        }

        hideTotpError();
        viewModel.confirmCode(code);
    }

    private void goHome(@NonNull NavController navController) {

        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(R.id.auth_nav, true)
                .build();

        NavRoutes.navigate(navController, R.id.cl_home_root, options);
    }

    private void backToLogin(@NonNull NavController navController) {
        navController.navigate(R.id.sv_auth_login_root);
    }

    // ----------------------------------------------------------------- error

    private void showError(@Nullable String message) {

        String text = message == null || message.isEmpty()
                ? "Đã xảy ra lỗi. Vui lòng thử lại."
                : message;

        // Loi o buoc nao thi hien o buoc do; dang o TOTP thi hien o o ma.
        if (viewModel.getStep().getValue() == GoogleOnboardingViewModel.Step.TOTP) {
            showTotpError(text);
        } else if (viewModel.getStep().getValue() == GoogleOnboardingViewModel.Step.PHONE) {
            showPhoneError(text);
        } else {
            Toast.makeText(requireContext(), text, Toast.LENGTH_LONG).show();
        }
    }

    private void showPhoneError(@NonNull String message) {
        binding.tvGooglePhoneError.setText(message);
        binding.tvGooglePhoneError.setVisibility(View.VISIBLE);
    }

    private void hidePhoneError() {
        binding.tvGooglePhoneError.setVisibility(View.GONE);
    }

    private void showTotpError(@Nullable String message) {
        binding.tvGoogleTotpError.setText(
                message == null || message.isEmpty() ? "Mã xác thực không đúng." : message);
        binding.tvGoogleTotpError.setVisibility(View.VISIBLE);
    }

    private void hideTotpError() {
        binding.tvGoogleTotpError.setVisibility(View.GONE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}