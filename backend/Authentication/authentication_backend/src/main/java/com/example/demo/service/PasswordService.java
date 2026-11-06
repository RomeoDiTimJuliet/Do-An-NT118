package com.example.demo.service;

import com.example.demo.dto.ForgotPasswordRequest;
import com.example.demo.dto.ResetPasswordRequest;
import com.example.demo.dto.ChangePasswordRequest;

import com.example.demo.entity.User;
import com.example.demo.entity.OtpChallenge;

import com.example.demo.repository.UserRepository;
import com.example.demo.repository.OtpChallengeRepository;
import com.example.demo.repository.AuthSessionRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Service
public class PasswordService {

    private static final String PASSWORD_RESET = "PASSWORD_RESET";
    private static final int MAX_ATTEMPTS = 5;

    private final UserRepository userRepository;
    private final OtpChallengeRepository otpRepository;
    private final AuthSessionRepository authSessionRepository;
    private final OtpService otpService;

    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    public PasswordService(
            UserRepository userRepository,
            OtpChallengeRepository otpRepository,
            AuthSessionRepository authSessionRepository,
            OtpService otpService
    ) {
        this.userRepository = userRepository;
        this.otpRepository = otpRepository;
        this.authSessionRepository = authSessionRepository;
        this.otpService = otpService;
    }

    // 1. QUÊN MẬT KHẨU
    public void forgotPassword(ForgotPasswordRequest request) {

        otpService.sendPasswordResetOtp(request);
    }

    // 2. ĐẶT LẠI MẬT KHẨU
    @Transactional
    public ResetResult resetPassword(
            ResetPasswordRequest request
    ) {

        validateNewPassword(
                request.newPassword(),
                request.confirmPassword()
        );

        var userOptional = userRepository
                .findByPhoneNumberForUpdate(request.phoneNumber());

        if (userOptional.isEmpty()) {
            return ResetResult.INVALID_OTP;
        }

        User user = userOptional.get();

        if (!user.isPhoneVerified()) {
            return ResetResult.INVALID_OTP;
        }

        var challengeOptional = otpRepository
                .findTopByUser_IdAndPurposeOrderByCreatedAtDesc(
                        user.getId(),
                        PASSWORD_RESET
                );

        if (challengeOptional.isEmpty()) {
            return ResetResult.INVALID_OTP;
        }

        OtpChallenge challenge = challengeOptional.get();

        OffsetDateTime now =
                OffsetDateTime.now(ZoneOffset.UTC);

        // OTP đã sử dụng
        if (challenge.getVerifiedAt() != null) {
            return ResetResult.INVALID_OTP;
        }

        // OTP hết hạn
        if (!challenge.getExpiresAt().isAfter(now)) {
            return ResetResult.EXPIRED_OTP;
        }

        // Đã nhập sai quá số lần
        if (challenge.getAttemptCount() >= MAX_ATTEMPTS) {
            return ResetResult.TOO_MANY_ATTEMPTS;
        }

        // Kiểm tra OTP
        if (!passwordEncoder.matches(
                request.otp(),
                challenge.getOtpHash()
        )) {

            challenge.setAttemptCount(
                    challenge.getAttemptCount() + 1
            );

            if (challenge.getAttemptCount() >= MAX_ATTEMPTS) {
                return ResetResult.TOO_MANY_ATTEMPTS;
            }

            return ResetResult.INVALID_OTP;
        }

        // Không cho dùng lại mật khẩu cũ
        if (passwordEncoder.matches(
                request.newPassword(),
                user.getPasswordHash()
        )) {
            return ResetResult.SAME_PASSWORD;
        }

        // Cập nhật mật khẩu mới
        user.setPasswordHash(
                passwordEncoder.encode(request.newPassword())
        );

        // Đánh dấu OTP đã sử dụng
        challenge.setVerifiedAt(now);

        // Thu hồi tất cả phiên đăng nhập cũ
        authSessionRepository.revokeAllActiveSessionsForUser(
                user.getId(),
                now
        );

        return ResetResult.SUCCESS;
    }

    // 3. ĐỔI MẬT KHẨU KHI ĐÃ ĐĂNG NHẬP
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

        // Kiểm tra mật khẩu hiện tại
        if (!passwordEncoder.matches(
                request.currentPassword(),
                user.getPasswordHash()
        )) {
            return ChangeResult.WRONG_CURRENT_PASSWORD;
        }

        // Mật khẩu mới không được trùng mật khẩu cũ
        if (passwordEncoder.matches(
                request.newPassword(),
                user.getPasswordHash()
        )) {
            return ChangeResult.SAME_PASSWORD;
        }

        OffsetDateTime now =
                OffsetDateTime.now(ZoneOffset.UTC);

        // Cập nhật mật khẩu
        user.setPasswordHash(
                passwordEncoder.encode(request.newPassword())
        );

        // Thu hồi tất cả session
        authSessionRepository.revokeAllActiveSessionsForUser(
                user.getId(),
                now
        );

        return ChangeResult.SUCCESS;
    }

    // 4. KIỂM TRA MẬT KHẨU MỚI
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
        INVALID_OTP,
        EXPIRED_OTP,
        TOO_MANY_ATTEMPTS,
        SAME_PASSWORD
    }

    public enum ChangeResult {
        SUCCESS,
        WRONG_CURRENT_PASSWORD,
        SAME_PASSWORD
    }
}
