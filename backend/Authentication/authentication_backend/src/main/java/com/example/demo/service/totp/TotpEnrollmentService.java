package com.example.demo.service.totp;

import com.example.demo.dto.TotpDTO.TotpConfirmResponse;
import com.example.demo.dto.TotpDTO.TotpSetupResponse;
import com.example.demo.entity.User;
import com.example.demo.exception.AppException;
import com.example.demo.exception.ErrorCode;
import com.example.demo.repository.UserRepository;
import com.example.demo.service.password.RecoveryCodeService;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

/**
 * Quan ly vong doi cua TOTP: cap secret, xac nhan ma dau tien,
 * cap ma khoi phuc.
 *
 * Luong dang ky:
 *   POST /auth/register     -> tra ve secret + otpauth URI trong data.totp
 *   (nguoi dung quet QR bang Google Authenticator)
 *   POST /auth/totp/confirm -> xac nhan ma 6 so, bat totp_enabled
 */
@Service
public class TotpEnrollmentService {

    private final UserRepository userRepository;
    private final TotpService totpService;
    private final RecoveryCodeService recoveryCodeService;

    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    public TotpEnrollmentService(
            UserRepository userRepository,
            TotpService totpService,
            RecoveryCodeService recoveryCodeService
    ) {
        this.userRepository = userRepository;
        this.totpService = totpService;
        this.recoveryCodeService = recoveryCodeService;
    }

    /**
     * Cap secret moi cho mot tai khoan chua xac minh.
     * Yeu cau mat khau de nguoi khac khong the chiem tai khoan
     * dang ky do dang.
     */
    @Transactional
    public TotpSetupResponse startSetup(
            String phoneNumber,
            String password
    ) {

        User user = userRepository
                .findByPhoneNumberForUpdate(phoneNumber)
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_CREDENTIALS,
                        "Số điện thoại hoặc mật khẩu không chính xác"
                ));

        if (password == null
                || password.getBytes(StandardCharsets.UTF_8).length > 72
                || !passwordEncoder.matches(
                        password,
                        user.getPasswordHash()
                )) {
            throw new AppException(ErrorCode.INVALID_CREDENTIALS,
                    "Số điện thoại hoặc mật khẩu không chính xác"
            );
        }

        if (user.isTotpEnabled()) {
            throw new AppException(ErrorCode.TOTP_ALREADY_ENABLED,
                    "Tài khoản đã bật xác thực hai lớp"
            );
        }

        String secret = totpService.generateSecret();

        user.setTotpSecret(secret);
        totpService.clearFailures(user);

        return toSetupResponse(user, secret);
    }

    /**
     * Cap lai secret TOTP cho mot tai khoan da co so dien thoai nhung
     * chua xac nhan (dung khi nguoi dung dang nhap Google lan dau roi
     * thoat giua buoc quet QR).
     *
     * Khong can mat khau vi tai khoan Google khong co mat khau, va
     * nguoi goi da duoc xac thuc bang ID token cua Google.
     */
    @Transactional
    public TotpSetupResponse issueSecret(User user) {

        if (user.isTotpEnabled()) {
            throw new AppException(ErrorCode.TOTP_ALREADY_ENABLED,
                    "Tài khoản đã bật xác thực hai lớp"
            );
        }

        String secret = totpService.generateSecret();

        user.setTotpSecret(secret);
        totpService.clearFailures(user);

        return toSetupResponse(user, secret);
    }

    /**
     * Xac nhan ma TOTP dau tien. Khi thanh cong:
     *  - bat totp_enabled
     *  - danh dau so dien thoai da xac minh (thay cho OTP SMS)
     *  - sinh 10 ma khoi phuc
     */
    @Transactional
    public ConfirmResult confirm(String phoneNumber, String code) {

        User user = userRepository
                .findByPhoneNumberForUpdate(phoneNumber)
                .orElse(null);

        if (user == null
                || user.getTotpSecret() == null
                || user.getTotpSecret().isBlank()) {
            return ConfirmResult.invalidCode();
        }

        if (user.isTotpEnabled()) {
            return ConfirmResult.alreadyEnabled();
        }

        if (totpService.isLocked(user)) {
            return ConfirmResult.tooManyAttempts();
        }

        Long matchedStep = totpService.verifyCode(
                user.getTotpSecret(),
                code
        );

        if (matchedStep == null) {

            boolean locked = totpService.recordFailure(user);

            return locked
                    ? ConfirmResult.tooManyAttempts()
                    : ConfirmResult.invalidCode();
        }

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        user.setTotpEnabled(true);
        user.setTotpConfirmedAt(now);
        user.setPhoneVerified(true);

        totpService.clearFailures(user);

        // Khong ap dung chong replay o buoc confirm: tai khoan chi
        // xac minh mot lan, con bao ve replay duoc dat o luong
        // dat lai mat khau (noi ma co the bi danh cap).
        List<String> recoveryCodes =
                recoveryCodeService.regenerate(user);

        return ConfirmResult.confirmed(
                new TotpConfirmResponse(
                        true,
                        true,
                        recoveryCodes
                )
        );
    }

    public TotpSetupResponse toSetupResponse(User user, String secret) {

        String accountName = user.getPhoneNumber();

        if (accountName == null || accountName.isBlank()) {
            // Tai khoan Google chua lien ket so dien thoai: dung email
            // lam nhan hien thi trong Google Authenticator.
            accountName = user.getEmail() == null
                    ? "studyy-user-" + user.getId()
                    : user.getEmail();
        }

        return new TotpSetupResponse(
                user.getId(),
                user.getPhoneNumber(),
                secret,
                totpService.buildOtpAuthUri(accountName, secret),
                totpService.getIssuer(),
                TotpService.ALGORITHM,
                TotpService.DIGITS,
                TotpService.PERIOD_SECONDS
        );
    }

    // ------------------------------------------------------------------

    public static final class ConfirmResult {

        public enum Status {
            CONFIRMED,
            INVALID_CODE,
            TOO_MANY_ATTEMPTS,
            ALREADY_ENABLED
        }

        private final Status status;
        private final TotpConfirmResponse data;

        private ConfirmResult(Status status, TotpConfirmResponse data) {
            this.status = status;
            this.data = data;
        }

        static ConfirmResult confirmed(TotpConfirmResponse data) {
            return new ConfirmResult(Status.CONFIRMED, data);
        }

        static ConfirmResult invalidCode() {
            return new ConfirmResult(Status.INVALID_CODE, null);
        }

        static ConfirmResult tooManyAttempts() {
            return new ConfirmResult(Status.TOO_MANY_ATTEMPTS, null);
        }

        static ConfirmResult alreadyEnabled() {
            return new ConfirmResult(Status.ALREADY_ENABLED, null);
        }

        public Status status() {
            return status;
        }

        public TotpConfirmResponse data() {
            return data;
        }
    }
}