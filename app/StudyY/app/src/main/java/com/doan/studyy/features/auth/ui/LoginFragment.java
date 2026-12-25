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

    /**Khoá arguments chứa resource id của thông báo cần hiện một lần.
     *
     * <p>Màn đổi mật khẩu đặt giá trị này khi quay về, để người dùng biết vì sao
     * mình bị đăng xuất thay vì tưởng app lỗi.*/
    public static final String ARG_MESSAGE_RES = "messageRes";

    private S01AuthLoginFragmentBinding binding;
    private LoginViewModel loginViewModel;
    private boolean isPasswordVisible = false;

    /**
     * Đang chờ kết quả mã khóa hay không — để không mở hai bảng chọn mã khóa
     * cùng lúc khi người dùng bấm liên tiếp.
     */
    private boolean passkeyInFlight;

    /** Đang chờ bảng chọn tài khoản Google; chặn bấm liên tiếp. */
    private boolean googleInFlight;

    /** Đường dự phòng khi Credential Manager của máy không trả kết quả. */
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
                // Đăng nhập xong quay lại không được thấy màn hình đăng nhập,
                // nhưng home_nav là nested graph nên phải qua NavRoutes.
                goHome(navController);
            } else if (resource.isError()) {
                setLoginLoading(false);

                if (resource.getError() != null && resource.getError().isAccountLocked()) {
                    com.doan.studyy.features.ban.BanCoordinator.openAccountLocked(
                            navController, resource.getError().getUserMessage());
                    return;
                }

                if (isPhoneNotVerified(resource.getError())) {
                    // Tài khoản đúng mật khẩu nhưng chưa kích hoạt: đăng ký xong
                    // rồi bỏ qua màn xác minh, hoặc xác minh thất bại trước đó.
                    // Đưa sang màn xác minh thay vì để người dùng gặp lại đúng
                    // lỗi này mỗi lần đăng nhập.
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
            // Xóa thông báo của lần trước: người dùng vừa sửa dữ liệu, để nguyên
            // dòng lỗi cũ sẽ gây hiểu nhầm là lần này cũng sai.
            showFormError(null);
            String username = getText(binding.etAuthEmailPhone);
            String password = getText(binding.etAuthPassword);
            loginViewModel.login(username, password);
        });

        binding.btnAuthLoginGoogle.setOnClickListener(v -> startGoogleLogin(navController));
    }

    /**
     * Theo dõi hai bước gọi server của đăng nhập bằng mã khóa.
     *
     * <p>Bước giữa (bảng chọn mã khóa) không qua ViewModel: {@link PasskeyClient}
     * cần Activity và trả kết quả bằng callback trên main thread.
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

            // Chỉ giao một lần: observe lại sau khi xoay màn hình sẽ nhận null.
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
                // Người dùng đóng bảng chọn mã khóa — không phải lỗi.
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

    /** Credential Manager không dùng được: mở bảng chọn của Google Play Services. */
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
     * Chuyển sang màn hoàn tất: màn đó đổi ID token lấy phiên, và chỉ hiện form
     * số điện thoại / TOTP khi tài khoản Google là tài khoản mới.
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

    /** Kết thúc một lần đăng nhập mã khóa (thành công, lỗi hoặc hủy). */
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
        // Đăng nhập xong quay lại không được thấy màn hình đăng nhập, nhưng
        // home_nav là nested graph nên phải qua NavRoutes.
        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(R.id.auth_nav, true)
                .build();

        NavRoutes.navigate(navController, R.id.cl_home_root, options);
    }

    /**
     * True khi backend từ chối vì số điện thoại chưa xác minh (403).
     *
     * <p>Không so sánh chuỗi thông báo (backend có thể đổi câu chữ): dùng
     * {@code ApiException.Kind}, thu được từ mã HTTP.
     *
     * <p>Chỉ chuyển sang màn xác minh khi người dùng đăng nhập bằng <strong>số điện
     * thoại</strong>: màn đó cần số để gọi {@code /auth/totp/setup}. Tài khoản đăng
     * nhập bằng email thì không có cách nào lấy số từ đây (chưa có token), nên
     * giữ nguyên thông báo lỗi thay vì đưa họ vào một màn hình không làm gì được.
     */
    private boolean isPhoneNotVerified(@Nullable ApiException error) {
        return error != null
                && error.getKind() == ApiException.Kind.FORBIDDEN
                && ValidationUtils.isValidVietnamesePhoneNumber(
                        getText(binding.etAuthEmailPhone));
    }

    /**
     * Đưa người dùng sang màn xác minh số điện thoại, mang theo định danh và
     * mật khẩu vừa nhập để họ không phải gõ lại.
     */
    private void goToVerification(@NonNull NavController navController) {

        String identifier = getText(binding.etAuthEmailPhone);
        String password = getText(binding.etAuthPassword);

        // Không có secret (tài khoản có từ trước): màn xác minh sẽ gọi
        // /auth/totp/setup để xin secret mới bằng chính mật khẩu này.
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
     * <p>{@code EditText.setError()} chỉ vẽ <strong>icon đỏ</strong> khi ô đang không có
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
