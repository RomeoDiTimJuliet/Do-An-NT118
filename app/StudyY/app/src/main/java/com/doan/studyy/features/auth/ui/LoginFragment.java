package com.doan.studyy.features.auth.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.core.utils.ValidationUtils;
import com.doan.studyy.databinding.S01AuthLoginFragmentBinding;
import com.doan.studyy.data.model.PasskeyOptions;
import com.doan.studyy.features.auth.data.GoogleSignInClient;
import com.doan.studyy.features.auth.data.LegacyGoogleSignIn;
import com.doan.studyy.features.auth.data.PasskeyClient;
import com.doan.studyy.features.auth.data.PendingVerification;
import com.doan.studyy.features.auth.viewmodel.LoginViewModel;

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
     * Dang cho ket qua ma khoa hay khong — de khong mo hai bang chon ma khoa
     * cung luc khi nguoi dung bam lien tiep.
     */
    private boolean passkeyInFlight;

    /** Dang cho bang chon tai khoan Google; chan bam lien tiep. */
    private boolean googleInFlight;

    /** Duong du phong khi Credential Manager cua may khong tra ket qua. */
    private final ActivityResultLauncher<Intent> legacyGoogleLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    result -> handleLegacyGoogleResult(result.getData()));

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

                if (resource.getError() != null && resource.getError().isAccountLocked()) {
                    com.doan.studyy.features.ban.BanCoordinator.openAccountLocked(
                            navController, resource.getError().getUserMessage());
                    return;
                }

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

        observePasskey(navController);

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

        binding.btnAuthLoginGoogle.setOnClickListener(v -> startGoogleLogin(navController));
    }

    /**
     * Theo doi hai buoc goi server cua dang nhap bang ma khoa.
     *
     * <p>Buoc giua (bang chon ma khoa) khong qua ViewModel: {@link PasskeyClient}
     * can Activity va tra ket qua bang callback tren main thread.
     */
    private void observePasskey(@NonNull NavController navController) {

        loginViewModel.getPasskeyOptionsState().observe(getViewLifecycleOwner(), resource -> {

            if (resource == null || binding == null) {
                return;
            }

            if (resource.isError()) {
                endPasskeyAttempt();
                showToast(resource.getErrorMessage());
                return;
            }

            if (!resource.isSuccess()) {
                return;
            }

            // Chi giao mot lan: observe lai sau khi xoay man hinh se nhan null.
            PasskeyOptions options = loginViewModel.takePasskeyOptions();

            if (options == null) {
                return;
            }

            if (!options.isUsable()) {
                endPasskeyAttempt();
                showToast("Máy chủ không trả về yêu cầu đăng nhập hợp lệ.");
                return;
            }

            openPasskeyPicker(options);
        });

        loginViewModel.getPasskeyLoginState().observe(getViewLifecycleOwner(), resource -> {

            if (resource == null || binding == null) {
                return;
            }

            if (resource.isLoading()) {
                setLoginLoading(true);
                return;
            }

            endPasskeyAttempt();

            if (resource.isError()) {
                showToast(resource.getErrorMessage());
                return;
            }

            if (resource.isSuccess()) {
                goHome(navController);
            }
        });
    }

    private void openPasskeyPicker(@NonNull PasskeyOptions options) {

        if (!isAdded()) {
            endPasskeyAttempt();
            return;
        }

        String requestId = options.getRequestId();

        new PasskeyClient(requireActivity()).get(options.getOptions(), new PasskeyClient.Callback() {

            @Override
            public void onSuccess(@NonNull String responseJson) {
                if (!isAdded() || loginViewModel == null) {
                    passkeyInFlight = false;
                    return;
                }
                loginViewModel.finishPasskeyLogin(requestId, responseJson);
            }

            @Override
            public void onCancelled() {
                // Nguoi dung dong bang chon ma khoa — khong phai loi.
                endPasskeyAttempt();
            }

            @Override
            public void onNoCredential() {
                endPasskeyAttempt();
                showToast(getString(R.string.msg_auth_passkey_none));
            }

            @Override
            public void onError(@NonNull String message) {
                endPasskeyAttempt();
                showToast(message);
            }
        });
    }

    // ------------------------------------------------------------------ google

    private void startGoogleLogin(@NonNull NavController navController) {

        if (googleInFlight || passkeyInFlight) {
            return;
        }

        if (!GoogleSignInClient.isConfigured()) {
            showToast("Đăng nhập Google chưa được cấu hình trong bản build này.");
            return;
        }

        googleInFlight = true;
        showFormError(null);
        setLoginLoading(true);

        new GoogleSignInClient(requireContext()).requestIdToken(
                new GoogleSignInClient.Callback() {

                    @Override
                    public void onToken(@NonNull String idToken) {
                        openGoogleOnboarding(navController, idToken);
                    }

                    @Override
                    public void onCancelled() {
                        endGoogleAttempt();
                    }

                    @Override
                    public void onError(@NonNull String message) {
                        endGoogleAttempt();
                        showToast(message);
                    }

                    @Override
                    public void onProviderUnavailable() {
                        launchLegacyGoogle();
                    }
                },
                this::isResumed);
    }

    /** Credential Manager khong dung duoc: mo bang chon cua Google Play Services. */
    private void launchLegacyGoogle() {

        if (!isAdded()) {
            googleInFlight = false;
            return;
        }

        try {
            legacyGoogleLauncher.launch(LegacyGoogleSignIn.signInIntent(requireContext()));
        } catch (RuntimeException e) {
            endGoogleAttempt();
            showToast(getString(R.string.msg_auth_google_failed));
        }
    }

    private void handleLegacyGoogleResult(@Nullable Intent data) {

        if (binding == null || !googleInFlight) {
            return;
        }

        if (data == null) {
            endGoogleAttempt();
            return;
        }

        LegacyGoogleSignIn.accountFrom(data)
                .addOnSuccessListener(account -> {
                    String idToken = account.getIdToken();
                    if (binding == null) {
                        googleInFlight = false;
                        return;
                    }
                    if (idToken == null || idToken.isEmpty()) {
                        endGoogleAttempt();
                        showToast(getString(R.string.msg_auth_google_failed));
                        return;
                    }
                    openGoogleOnboarding(NavHostFragment.findNavController(this), idToken);
                })
                .addOnFailureListener(e -> {
                    endGoogleAttempt();
                    int status = LegacyGoogleSignIn.statusOf(e);
                    if (status != LegacyGoogleSignIn.STATUS_CANCELLED) {
                        showToast(LegacyGoogleSignIn.describeStatus(status));
                    }
                });
    }

    /**
     * Chuyen sang man hoan tat: man do doi ID token lay phien, va chi hien form
     * so dien thoai / TOTP khi tai khoan Google la tai khoan moi.
     */
    private void openGoogleOnboarding(@NonNull NavController navController,
                                      @NonNull String idToken) {

        if (!isAdded() || binding == null) {
            googleInFlight = false;
            return;
        }

        endGoogleAttempt();

        Bundle args = new Bundle();
        args.putString(GoogleOnboardingFragment.ARG_ID_TOKEN, idToken);
        NavRoutes.navigate(navController, R.id.cl_auth_google_onboarding_root, null, args);
    }

    private void endGoogleAttempt() {
        googleInFlight = false;
        setLoginLoading(false);
    }

    /** Ket thuc mot lan dang nhap ma khoa (thanh cong, loi hoac huy). */
    private void endPasskeyAttempt() {
        passkeyInFlight = false;
        setLoginLoading(false);
    }

    private void showToast(@Nullable String message) {
        if (binding == null || !isAdded() || message == null || message.isEmpty()) {
            return;
        }
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
    }

    /** Hiện loading phủ toàn màn hình cho cả bảng chọn mã khóa và request API. */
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
