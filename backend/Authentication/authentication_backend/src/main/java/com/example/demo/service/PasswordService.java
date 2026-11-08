package com.example.demo.service;

import com.example.demo.dto.ForgotPasswordRequest;
import com.example.demo.dto.ResetPasswordRequest;
import com.example.demo.dto.ChangePasswordRequest;

import com.example.demo.entity.User;

import com.example.demo.repository.UserRepository;
import com.example.demo.repository.AuthSessionRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Service
public class PasswordService {

    private final UserRepository userRepository;
    private final AuthSessionRepository authSessionRepository;
    private final TotpService totpService;
    private final RecoveryCodeService recoveryCodeService;

    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    public PasswordService(
            UserRepository userRepository,
            AuthSessionRepository authSessionRepository,
            TotpService totpService,
            RecoveryCodeService recoveryCodeService
    ) {
        this.userRepository = userRepository;
        this.authSessionRepository = authSessionRepository;
        this.totpService = totpService;
        this.recoveryCodeService = recoveryCodeService;
    }

    /**
     * Buoc 1 cua quen mat khau: khong gui OTP nua.
     *
     * Khong lam gi ngoai viec validate format, va LUON tra ve cung
     * mot thong bao de khong lo thong tin so dien thoai co ton tai
     * hay khong (chong enumeration).
     */
    public void forgotPassword(ForgotPasswordRequest request) {
        // No-op co chu dich.
    }

    /**
     * Buoc 2: dat lai mat khau bang ma TOTP 6 so hoac ma khoi phuc.
     */
    @Transactional
    public ResetResult resetPassword(ResetPasswordRequest request) {

        validateNewPassword(
                request.newPassword(),
                request.confirmPassword()
        );

        User user = userRepository
                .findByPhoneNumberForUpdate(request.phoneNumber())
                .orElse(null);

        // Khong tiet lo tai khoan co ton tai hay khong
        if (user == null
                || !user.isTotpEnabled()
                || user.getTotpSecret() == null) {
            return ResetResult.INVALID_CODE;
        }

        if (totpService.isLocked(user)) {
            return ResetResult.TOO_MANY_ATTEMPTS;
        }

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        boolean verified = false;

        Long matchedStep = totpService.verifyCode(
                user.getTotpSecret(),
                request.code()
        );

        if (matchedStep != null
                && !totpService.isReplay(user, matchedStep)) {

            verified = true;
            totpService.markUsed(user, matchedStep);

        } else if (recoveryCodeService.consume(
                user,
                request.code()
        )) {
            // Ma khoi phuc da duoc danh dau usedAt trong transaction nay
            verified = true;
        }

        if (!verified) {

            boolean locked = totpService.recordFailure(user);

            return locked
                    ? ResetResult.TOO_MANY_ATTEMPTS
                    : ResetResult.INVALID_CODE;
        }

        // Khong cho dung lai mat khau cu.
        //
        // Buoc xac thuc phia tren da danh dau ma TOTP / ma khoi phuc la da
        // dung. Neu mat khau moi trung mat khau cu thi khong duoc phep tieu
        // ton ma cua nguoi dung, nen phai rollback lai toan bo giao dich.
        if (user.getPasswordHash() != null
                && passwordEncoder.matches(
                        request.newPassword(),
                        user.getPasswordHash()
                )) {
            TransactionAspectSupport.currentTransactionStatus()
                    .setRollbackOnly();
            return ResetResult.SAME_PASSWORD;
        }

        user.setPasswordHash(
                passwordEncoder.encode(request.newPassword())
        );

        totpService.clearFailures(user);

        // Thu hoi tat ca phien dang nhap cu
        authSessionRepository.revokeAllActiveSessionsForUser(
                user.getId(),
                now
        );

        return ResetResult.SUCCESS;
    }

    // 3. DOI MAT KHAU KHI DA DANG NHAP
    @Transactional
    public ChangeResult changePassword(
            Long userId,
            ChangePasswordRequest request
    ) {

        validateNewPassword(
                request.newPassword(),
                request.confirmPassword()
        );

        User user = userRepository
                .findByIdForUpdate(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Tài khoản không hợp lệ"
                        )
                );

        // Kiem tra mat khau hien tai.
        //
        // Tai khoan tao bang Google co the chua dat mat khau
        // (password_hash = NULL). Khi do day la lan dat mat khau dau
        // tien: khong co gi de doi chieu, va nguoi dung da duoc xac
        // thuc bang phien hien tai.
        if (user.getPasswordHash() != null) {

            String current = request.currentPassword();

            if (current == null
                    || current.isEmpty()
                    || !passwordEncoder.matches(
                            current,
                            user.getPasswordHash()
                    )) {
                return ChangeResult.WRONG_CURRENT_PASSWORD;
            }
        }

        // Mat khau moi khong duoc trung mat khau cu
        if (user.getPasswordHash() != null
                && passwordEncoder.matches(
                        request.newPassword(),
                        user.getPasswordHash()
                )) {
            return ChangeResult.SAME_PASSWORD;
        }

        OffsetDateTime now =
                OffsetDateTime.now(ZoneOffset.UTC);

        user.setPasswordHash(
                passwordEncoder.encode(request.newPassword())
        );

        authSessionRepository.revokeAllActiveSessionsForUser(
                user.getId(),
                now
        );

        return ChangeResult.SUCCESS;
    }

    // 4. KIEM TRA MAT KHAU MOI
    private void validateNewPassword(
            String newPassword,
            String confirmPassword
    ) {

        if (newPassword == null
                || newPassword.isBlank()
                || newPassword.length() < 8
                || newPassword.length() > 72) {

            throw new IllegalArgumentException(
                    "Mật khẩu phải từ 8 đến 72 ký tự"
            );
        }

        if (newPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException(
                    "Mật khẩu vượt quá 72 byte UTF-8"
            );
        }

        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException(
                    "Mật khẩu xác nhận không khớp"
            );
        }
    }

    public enum ResetResult {
        SUCCESS,
        INVALID_CODE,
        TOO_MANY_ATTEMPTS,
        SAME_PASSWORD
    }

    public enum ChangeResult {
        SUCCESS,
        WRONG_CURRENT_PASSWORD,
        SAME_PASSWORD
    }
}