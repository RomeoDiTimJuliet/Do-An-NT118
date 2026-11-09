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
import com.doan.studyy.databinding.S01AuthLoginFragmentBinding;
import com.doan.studyy.data.model.GoogleLoginResult;
import com.doan.studyy.features.auth.data.GoogleSignInClient;
import com.doan.studyy.features.auth.viewmodel.LoginViewModel;

public final class LoginFragment extends AuthFragment {

    private S01AuthLoginFragmentBinding binding;
    private LoginViewModel loginViewModel;
    private boolean isPasswordVisible = false;

    /**
     * ID token cua lan dang nhap Google vua roi. Can giu lai de truyen sang man
     * hinh hoan tat tai khoan: nguoi dung vua chon tai khoan xong, khong nen
     * bat ho chon lai lan nua.
     */
    @Nullable
    private String googleIdToken;

    // Khởi tạo giao diện, lắng nghe LiveData và thiết lập các sự kiện click
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        NavController navController = NavHostFragment.findNavController(this);
        binding = S01AuthLoginFragmentBinding.bind(view);
        loginViewModel = new ViewModelProvider(this).get(LoginViewModel.class);

        // Đăng ký Observer một lần duy nhất tại đây để nhận lỗi định dạng
        loginViewModel.getUsernameFormatValid().observe(getViewLifecycleOwner(), isValid -> {
            if (isValid != null) {
                binding.etAuthEmailPhone.setError(!isValid ? "Sai định dạng" : null);
            }
        });

        // Lắng nghe lỗi để trống mật khẩu
        loginViewModel.getPasswordEmptyError().observe(getViewLifecycleOwner(), isEmpty -> {
            if (isEmpty != null) {
                binding.etAuthPassword.setError(isEmpty ? "Vui lòng nhập mật khẩu" : null);
            }
        });

        // Lắng nghe kết quả kiểm tra tài khoản & mật khẩu từ DB (qua Repository)
        loginViewModel.getLoginState().observe(getViewLifecycleOwner(), resource -> {
            if (resource == null) return;

            binding.btnAuthLogin.setEnabled(!resource.isLoading());

            if (resource.isSuccess()) {
                // Dang nhap xong quay lai khong duoc thay man hinh dang nhap,
                // nhung home_nav la nested graph nen phai qua NavRoutes.
                goHome(navController);
            } else if (resource.isError()) {
                binding.etAuthPassword.setError(resource.getErrorMessage());
            }
        });

        observeGoogle(navController);

        // Đổi trạng thái ẩn/hiện mật khẩu khi nhấn icon con mắt bằng hàm tiện ích từ AuthFragment
        binding.btnAuthTogglePassword.setOnClickListener(v -> {
            isPasswordVisible = !isPasswordVisible;
            togglePassword(binding.etAuthPassword, binding.btnAuthTogglePassword, isPasswordVisible);
        });

        // Gửi thông tin username và password sang ViewModel khi nhấn nút đăng nhập
        binding.btnAuthLogin.setOnClickListener(v -> {
            String username = getText(binding.etAuthEmailPhone);
            String password = getText(binding.etAuthPassword);
            loginViewModel.login(username, password);
        });

        // Dang nhap Google: Credential Manager lay ID token, gui len backend.
        // Tai khoan Google moi -> backend tra linkToken, phai qua man hinh
        // hoan tat (gan so + TOTP) truoc khi co phien.
        GoogleSignInClient googleSignIn = new GoogleSignInClient(requireContext());

        binding.btnAuthLoginGoogle.setOnClickListener(v -> {

            binding.btnAuthLoginGoogle.setEnabled(false);

            googleSignIn.requestIdToken(new GoogleSignInClient.Callback() {

                @Override
                public void onToken(@NonNull String idToken) {
                    if (binding != null) {
                        binding.btnAuthLoginGoogle.setEnabled(true);
                    }
                    googleIdToken = idToken;
                    loginViewModel.loginWithGoogle(idToken);
                }

                @Override
                public void onCancelled() {
                    if (binding != null) {
                        binding.btnAuthLoginGoogle.setEnabled(true);
                    }
                    // Nguoi dung dong bang chon tai khoan — khong phai loi.
                }

                @Override
                public void onError(@NonNull String message) {
                    if (binding != null) {
                        binding.btnAuthLoginGoogle.setEnabled(true);
                        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                    }
                }
            });
        });
    }

    /**
     * Xu ly ket qua {@code POST /auth/oauth/google}.
     *
     * <p>Ba kha nang:
     * <ul>
     *   <li>Co phien: tai khoan Google da hoan tat -> vao thang trang chu.</li>
     *   <li>{@code nextStep = PHONE/TOTP}: chuyen sang man hinh hoan tat, mang
     *       theo ID token de khong phai chon tai khoan lai.</li>
     *   <li>Loi: hien ngay tai cho.</li>
     * </ul>
     */
    private void observeGoogle(@NonNull NavController navController) {

        loginViewModel.getGoogleState().observe(getViewLifecycleOwner(), resource -> {

            if (resource == null || binding == null) {
                return;
            }

            binding.btnAuthLoginGoogle.setEnabled(!resource.isLoading());

            if (resource.isError()) {
                Toast.makeText(requireContext(),
                        resource.getErrorMessage(), Toast.LENGTH_LONG).show();
                return;
            }

            if (!resource.isSuccess() || resource.getData() == null) {
                return;
            }

            GoogleLoginResult result = resource.getData();

            if (result.hasSession()) {
                // Tai khoan Google da hoan tat onboarding.
                goHome(navController);
                return;
            }

            if (googleIdToken == null || googleIdToken.isEmpty()) {
                Toast.makeText(requireContext(),
                        "Phiên đăng nhập Google đã hết. Vui lòng thử lại.",
                        Toast.LENGTH_LONG).show();
                return;
            }

            Bundle args = new Bundle();
            args.putString(GoogleOnboardingFragment.ARG_ID_TOKEN, googleIdToken);

            NavOptions options = new NavOptions.Builder()
                    .setPopUpTo(R.id.sv_auth_login_root, true)
                    .build();

            NavRoutes.navigate(
                    navController,
                    R.id.cl_auth_google_onboarding_root,
                    options,
                    args
            );
        });
    }

    private void goHome(@NonNull NavController navController) {

        // Dang nhap xong quay lai khong duoc thay man hinh dang nhap, nhung
        // home_nav la nested graph nen phai qua NavRoutes.
        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(R.id.auth_nav, true)
                .build();

        NavRoutes.navigate(navController, R.id.cl_home_root, options);
    }

    // Giải phóng view binding khi view bị hủy
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}