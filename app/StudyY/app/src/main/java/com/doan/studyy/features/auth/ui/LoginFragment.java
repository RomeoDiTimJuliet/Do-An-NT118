package com.doan.studyy.features.auth.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.core.utils.ValidationUtils;
import com.doan.studyy.databinding.S01AuthLoginFragmentBinding;
import com.doan.studyy.data.model.GoogleLoginResult;
import com.doan.studyy.features.auth.data.GoogleSignInClient;
import com.doan.studyy.features.auth.data.LegacyGoogleSignIn;
import com.doan.studyy.features.auth.data.PendingVerification;
import com.doan.studyy.features.auth.viewmodel.LoginViewModel;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;

public final class LoginFragment extends AuthFragment {

    /**
     * Khoá arguments chứa resource id của thông báo cần hiện một lần.
     *
     * <p>Màn đổi mật khẩu đặt giá trị này khi quay về, để người dùng biết vì sao
     * mình bị đăng xuất thay vì tưởng app lỗi.
     */
    public static final String ARG_MESSAGE_RES = "messageRes";

    private S01AuthLoginFragmentBinding binding;
    private LoginViewModel loginViewModel;
    private boolean isPasswordVisible = false;

    /**
     * Duong du phong khi Credential Manager khong tra ket qua.
     *
     * <p>Tren may vivo, dich vu chon tai khoan cua he dieu hanh bi kill ngay
     * khi khoi dong nen `getCredentialAsync` khong bao gio goi callback (xem
     * {@link GoogleSignInClient}). Khi do mo thang Google Sign-In cu — no noi
     * truc tiep voi Google Play Services, khong di qua provider cua OEM.
     *
     * <p>Phai dang ky trong `onCreate` (truoc `STARTED`), neu khong
     * `registerForActivityResult` nem IllegalStateException.
     */
    @Nullable
    private ActivityResultLauncher<Intent> legacyGoogleLauncher;

    /**
     * Dang cho ket qua Google hay khong — de khong mo hai bang chon tai khoan
     * cung luc khi nguoi dung bam lien tiep.
     */
    private boolean googleSignInInFlight;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Phai dang ky truoc khi Fragment o trang thai STARTED. Ket qua tra ve
        // tu Google Sign-In cu (activity cua GMS), khong phai tu app.
        legacyGoogleLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> handleLegacyResult(result.getResultCode(), result.getData())
        );
    }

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
                showFormError(!isValid ? "Email hoặc số điện thoại sai định dạng." : null);
            }
        });

        // Lắng nghe lỗi để trống mật khẩu
        loginViewModel.getPasswordEmptyError().observe(getViewLifecycleOwner(), isEmpty -> {
            if (isEmpty != null) {
                binding.etAuthPassword.setError(isEmpty ? "Vui lòng nhập mật khẩu" : null);
                showFormError(isEmpty ? "Vui lòng nhập mật khẩu." : null);
            }
        });

        // Lắng nghe kết quả kiểm tra tài khoản & mật khẩu từ DB (qua Repository)
        loginViewModel.getLoginState().observe(getViewLifecycleOwner(), resource -> {
            if (resource == null) return;

            binding.btnAuthLogin.setEnabled(!resource.isLoading());
            if (resource.isLoading()) {
                setLoginLoading(true);
            }

            if (resource.isSuccess()) {
                setLoginLoading(false);
                // Dang nhap xong quay lai khong duoc thay man hinh dang nhap,
                // nhung home_nav la nested graph nen phai qua NavRoutes.
                goHome(navController);
            } else if (resource.isError()) {
                setLoginLoading(false);

                if (isPhoneNotVerified(resource.getError())) {
                    // Tai khoan dung mat khau nhung chua kich hoat: dang ky xong
                    // roi bo qua man xac minh, hoac xac minh that bai truoc do.
                    // Dua sang man xac minh thay vi de nguoi dung gap lai dung
                    // loi nay moi lan dang nhap.
                    goToVerification(navController);
                    return;
                }

                binding.etAuthPassword.setError(resource.getErrorMessage());
                showFormError(describeLoginError(resource.getError(),
                        resource.getErrorMessage()));
            }
        });

        observeGoogle(navController);

        // Thông báo một lần từ màn trước (ví dụ "Đã đổi mật khẩu, vui lòng đăng
        // nhập lại"). Dùng Toast thay vì Snackbar vì màn đăng nhập là toàn màn
        // hình và không có CoordinatorLayout để neo Snackbar.
        showMessageFromArguments();

        // Đổi trạng thái ẩn/hiện mật khẩu khi nhấn icon con mắt bằng hàm tiện ích từ AuthFragment
        binding.btnAuthTogglePassword.setOnClickListener(v -> {
            isPasswordVisible = !isPasswordVisible;
            togglePassword(binding.etAuthPassword, binding.btnAuthTogglePassword, isPasswordVisible);
        });

        // Gửi thông tin username và password sang ViewModel khi nhấn nút đăng nhập
        binding.btnAuthLogin.setOnClickListener(v -> {
            // Xoa thong bao cua lan truoc: nguoi dung vua sua du lieu, de nguyen
            // dong loi cu se gay hieu nham la lan nay cung sai.
            showFormError(null);
            String username = getText(binding.etAuthEmailPhone);
            String password = getText(binding.etAuthPassword);
            loginViewModel.login(username, password);
        });

        // Dang nhap Google: Credential Manager lay ID token, gui len backend.
        // Tai khoan Google moi -> backend tra linkToken, phai qua man hinh
        // hoan tat (gan so + TOTP) truoc khi co phien.
        GoogleSignInClient googleSignIn = new GoogleSignInClient(requireContext());

        binding.btnAuthLoginGoogle.setOnClickListener(v -> {

            if (googleSignInInFlight) {
                return;
            }
            googleSignInInFlight = true;
            setLoginLoading(true);

            googleSignIn.requestIdToken(new GoogleSignInClient.Callback() {

                @Override
                public void onToken(@NonNull String idToken) {
                    googleSignInInFlight = false;
                    loginViewModel.rememberGoogleIdToken(idToken);
                    loginViewModel.loginWithGoogle(idToken);
                }

                @Override
                public void onCancelled() {
                    googleSignInInFlight = false;
                    setLoginLoading(false);
                    // Nguoi dung dong bang chon tai khoan — khong phai loi.
                }

                @Override
                public void onError(@NonNull String message) {
                    googleSignInInFlight = false;
                    setLoginLoading(false);
                    if (binding != null && isAdded()) {
                        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                    }
                }

                @Override
                public void onProviderUnavailable() {
                    // Provider cua he dieu hanh khong tra ket qua (vivo kill
                    // com.vivo.credentialmanager ngay khi khoi dong). Khong
                    // bao loi — mo duong Google Sign-In cu di thang qua GMS.
                    startLegacyGoogleSignIn();
                }
            }, () -> isAdded()
                    && getLifecycle().getCurrentState()
                            .isAtLeast(Lifecycle.State.RESUMED));
        });
    }

    /**
     * Mo bang chon tai khoan cua Google Play Services (Google Sign-In cu).
     *
     * <p>Duong du phong cho may co provider Credential Manager bi hong — xem
     * {@link GoogleSignInClient}. Khong dung Credential Manager nen khong phu
     * thuoc dich vu cua OEM.
     */
    private void startLegacyGoogleSignIn() {

        if (legacyGoogleLauncher == null || !isAdded()) {
            googleSignInInFlight = false;
            setLoginLoading(false);
            return;
        }

        try {
            legacyGoogleLauncher.launch(
                    LegacyGoogleSignIn.signInIntent(requireContext()));
        } catch (RuntimeException e) {
            googleSignInInFlight = false;
            setLoginLoading(false);
            Toast.makeText(requireContext(),
                    "Không mở được Google Play Services để đăng nhập.",
                    Toast.LENGTH_LONG).show();
        }
    }

    /** Ket qua tra ve tu activity cua Google Play Services. */
    private void handleLegacyResult(int resultCode, @Nullable Intent data) {

        googleSignInInFlight = false;

        // Google may return RESULT_CANCELED with an error status in the intent.
        // Read that status instead of silently treating every failure as a cancel.
        if (data == null) {
            setLoginLoading(false);
            return;
        }

        LegacyGoogleSignIn.accountFrom(data)
                .addOnSuccessListener(account -> {
                    // Task cua GMS co the hoan tat sau khi Fragment da bi huy
                    // (nguoi dung bam Back hoac xoay may): requireContext() luc
                    // do nem IllegalStateException va lam app chet.
                    if (!isAdded() || loginViewModel == null) {
                        setLoginLoading(false);
                        return;
                    }
                    String idToken = idTokenOf(account);
                    if (idToken == null || idToken.isEmpty()) {
                        setLoginLoading(false);
                        Toast.makeText(requireContext(),
                                "Google không trả về mã đăng nhập. Vui lòng thử lại.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    loginViewModel.rememberGoogleIdToken(idToken);
                    loginViewModel.loginWithGoogle(idToken);
                })
                .addOnFailureListener(error -> {
                    if (!isAdded()) {
                        return;
                    }
                    int status = LegacyGoogleSignIn.statusOf(error);
                    setLoginLoading(false);
                    if (status == LegacyGoogleSignIn.STATUS_CANCELLED) {
                        return;
                    }
                    Toast.makeText(requireContext(),
                            LegacyGoogleSignIn.describeStatus(status),
                            Toast.LENGTH_LONG).show();
                });
    }

    /** Hiện loading phủ toàn màn hình cho cả provider Google và request API. */
    private void setLoginLoading(boolean loading) {
        if (binding == null) {
            return;
        }
        binding.layoutAuthLoginLoading.setVisibility(
                loading ? View.VISIBLE : View.GONE);
        binding.btnAuthLogin.setEnabled(!loading);
        binding.btnAuthLoginGoogle.setEnabled(!loading);
        binding.etAuthEmailPhone.setEnabled(!loading);
        binding.etAuthPassword.setEnabled(!loading);
        binding.btnAuthTogglePassword.setEnabled(!loading);
        binding.layoutAuthLoginLoading.setContentDescription(
                loading ? getString(R.string.progress_auth_login) : null);
    }

    @Nullable
    private static String idTokenOf(@Nullable GoogleSignInAccount account) {
        return account == null ? null : account.getIdToken();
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

            setLoginLoading(resource.isLoading());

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

            if (loginViewModel.rememberedGoogleIdToken() == null || loginViewModel.rememberedGoogleIdToken().isEmpty()) {
                Toast.makeText(requireContext(),
                        "Phiên đăng nhập Google đã hết. Vui lòng thử lại.",
                        Toast.LENGTH_LONG).show();
                return;
            }

            Bundle args = new Bundle();
            args.putString(GoogleOnboardingFragment.ARG_ID_TOKEN, loginViewModel.rememberedGoogleIdToken());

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

    /** Thông báo một lần từ màn trước, không lặp lại khi xoay màn hình. */
    private void showMessageFromArguments() {

        Bundle args = getArguments();

        if (args == null) {
            return;
        }

        int messageRes = args.getInt(ARG_MESSAGE_RES, 0);

        if (messageRes == 0) {
            return;
        }

        Toast.makeText(requireContext(), messageRes, Toast.LENGTH_LONG).show();

        // Xoá khỏi arguments sau khi hiện: xoay màn hình hoặc back về đây sẽ
        // không hiện lại thông báo đã đọc.
        args.remove(ARG_MESSAGE_RES);
    }

    private void goHome(@NonNull NavController navController) {
        // Dang nhap xong quay lai khong duoc thay man hinh dang nhap, nhung
        // home_nav la nested graph nen phai qua NavRoutes.
        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(R.id.auth_nav, true)
                .build();

        NavRoutes.navigate(navController, R.id.cl_home_root, options);
    }

    /**
     * True khi backend tu choi vi so dien thoai chua xac minh (403).
     *
     * <p>Khong so sanh chuoi thong bao (backend co the doi cau chu): dung
     * {@code ApiException.Kind}, thu duoc tu ma HTTP.
     *
     * <p>Chi chuyen sang man xac minh khi nguoi dung dang nhap bang **so dien
     * thoai**: man do can so de goi {@code /auth/totp/setup}. Tai khoan dang
     * nhap bang email thi khong co cach nao lay so tu day (chua co token), nen
     * giu nguyen thong bao loi thay vi dua ho vao mot man hinh khong lam gi duoc.
     */
    private boolean isPhoneNotVerified(@Nullable ApiException error) {
        return error != null
                && error.getKind() == ApiException.Kind.FORBIDDEN
                && ValidationUtils.isValidVietnamesePhoneNumber(
                        getText(binding.etAuthEmailPhone));
    }

    /**
     * Dua nguoi dung sang man xac minh so dien thoai, mang theo dinh danh va
     * mat khau vua nhap de ho khong phai go lai.
     */
    private void goToVerification(@NonNull NavController navController) {

        String identifier = getText(binding.etAuthEmailPhone);
        String password = getText(binding.etAuthPassword);

        // Khong co secret (tai khoan co tu truoc): man xac minh se goi
        // /auth/totp/setup de xin secret moi bang chinh mat khau nay.
        PendingVerification.put(new PendingVerification.Entry(
                identifier,
                password,
                null,
                null
        ));

        NavRoutes.navigate(navController, R.id.sv_auth_verify_phone_root);
    }

    /**
     * Hiện lỗi thành một dòng chữ đỏ dưới ô mật khẩu.
     *
     * <p>{@code EditText.setError()} chỉ vẽ **icon đỏ** khi ô đang không có
     * focus, và trên màn này thường không có ô nào focus (người dùng vừa bấm
     * nút). Người dùng chỉ thấy một chấm đỏ, không biết sai ở đâu — nên cần
     * thêm dòng chữ. {@code tv_auth_false_case} là ô chữ đỏ có sẵn trong
     * layout Figma, trước đây bỏ trống.
     */
    private void showFormError(@Nullable String message) {

        if (binding == null) {
            return;
        }

        if (message == null || message.trim().isEmpty()) {
            binding.tvAuthFalseCase.setText(null);
            binding.tvAuthFalseCase.setVisibility(View.GONE);
            return;
        }

        binding.tvAuthFalseCase.setText(message);
        binding.tvAuthFalseCase.setVisibility(View.VISIBLE);
    }

    /**
     * Diễn giải lỗi đăng nhập theo cách người dùng hiểu được.
     *
     * <p>Xem {@link LoginErrorText} — phần quyết định câu chữ nằm ở đó để test
     * được mà không cần Android.
     */
    @NonNull
    private String describeLoginError(@Nullable ApiException error,
                                      @Nullable String message) {

        return LoginErrorText.describe(
                error == null ? null : error.getKind(),
                getText(binding.etAuthEmailPhone),
                message
        );
    }

    // Giải phóng view binding khi view bị hủy
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
