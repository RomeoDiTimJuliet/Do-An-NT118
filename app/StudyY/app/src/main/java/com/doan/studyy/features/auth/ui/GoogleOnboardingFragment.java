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
 * Hoàn tất tài khoản Google mới: gắn số điện thoại rồi kích hoạt TOTP.
 *
 * <p>Màn hình dùng chung cho hai bước, ẩn/hiện hai nhóm view theo
 * {@link GoogleOnboardingViewModel.Step}. Nhận {@code idToken} từ Bundle (do
 * {@code LoginFragment} truyền sang) để không phải mở bảng chọn tài khoản lần
 * nữa — người dùng vừa chọn xong.
 */
public final class GoogleOnboardingFragment extends AuthFragment {

    /** Khóa Bundle chứa Google ID token, do LoginFragment truyền sang. */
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

        // Chỉ gọi bước 1 một lần. Xoay màn hình sẽ tạo lại Fragment nhưng
        // ViewModel còn giữ state, nên không gọi lại (tránh tốn thêm một lần
        // xác minh token và có thể làm hỏng linkToken đang dùng).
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

            // Tài khoản đã có SĐT nhưng chưa TOTP: không còn QR nào được lưu,
            // phải xin lại từ server.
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

        // Hiện secret để nhập tay khi camera không quét được. Nhóm 4 ký tự cho
        // dễ đọc.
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

        // Backend tự lấy tên từ Google; để null để không ghi đè.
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

        // Lỗi ở bước nào thì hiện ở bước đó; đang ở TOTP thì hiện ở ô mã.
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