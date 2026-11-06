package com.example.demo.service;

import com.example.demo.dto.SendOtpRequest;
import com.example.demo.dto.VerifyOtpRequest;
import com.example.demo.dto.ForgotPasswordRequest;
import com.example.demo.entity.OtpChallenge;
import com.example.demo.entity.User;
import com.example.demo.repository.OtpChallengeRepository;
import com.example.demo.repository.UserRepository;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Locale;

@Service
public class OtpService {

    private static final String REGISTER = "REGISTER";
    private static final String PASSWORD_RESET = "PASSWORD_RESET";

    private static final int OTP_LENGTH_RANGE = 1_000_000;
    private static final int OTP_EXPIRY_MINUTES = 5;
    private static final int RESEND_COOLDOWN_SECONDS = 60;
    private static final int MAX_ATTEMPTS = 5;

    private final UserRepository userRepository;
    private final OtpChallengeRepository otpRepository;
    private final OtpSender otpSender;

    private final SecureRandom secureRandom = new SecureRandom();
    private final BCryptPasswordEncoder otpEncoder =
            new BCryptPasswordEncoder();

    public OtpService(
            UserRepository userRepository,
            OtpChallengeRepository otpRepository,
            OtpSender otpSender
    ) {
        this.userRepository = userRepository;
        this.otpRepository = otpRepository;
        this.otpSender = otpSender;
    }

    @Transactional
    public void sendRegistrationOtp(SendOtpRequest request) {

        User user = userRepository
                .findByPhoneNumberForUpdate(request.phoneNumber())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Không thể gửi OTP cho số điện thoại này"
                        )
                );

        if (user.isPhoneVerified()) {
            throw new IllegalArgumentException(
                    "Số điện thoại đã được xác minh"
            );
        }

        OffsetDateTime now =
                OffsetDateTime.now(ZoneOffset.UTC);

        var latestOtp = otpRepository
                .findTopByUser_IdAndPurposeOrderByCreatedAtDesc(
                        user.getId(),
                        REGISTER
                );

        if (latestOtp.isPresent()) {

            OffsetDateTime nextAllowedTime =
                    latestOtp.get()
                            .getCreatedAt()
                            .plusSeconds(RESEND_COOLDOWN_SECONDS);

            if (now.isBefore(nextAllowedTime)) {
                throw new IllegalArgumentException(
                        "Vui lòng chờ 60 giây trước khi gửi lại OTP"
                );
            }
        }

        String otp = String.format(
                Locale.ROOT,
                "%06d",
                secureRandom.nextInt(OTP_LENGTH_RANGE)
        );

        OtpChallenge challenge = new OtpChallenge();

        challenge.setUser(user);
        challenge.setPhoneNumber(user.getPhoneNumber());
        challenge.setPurpose(REGISTER);
        challenge.setOtpHash(otpEncoder.encode(otp));
        challenge.setAttemptCount(0);
        challenge.setExpiresAt(
                now.plusMinutes(OTP_EXPIRY_MINUTES)
        );

        otpRepository.save(challenge);

        // Chỉ gửi OTP sau khi transaction commit thành công.
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        otpSender.send(user.getPhoneNumber(), otp);
                    }
                }
        );
    }


    @Transactional
    public void sendPasswordResetOtp(
            ForgotPasswordRequest request
    ) {

        // 1. Tìm tài khoản và khóa User trong transaction
        var userOptional = userRepository
                .findByPhoneNumberForUpdate(
                        request.phoneNumber()
                );

        // Không tiết lộ số điện thoại có tồn tại hay không
        if (userOptional.isEmpty()) {
            return;
        }

        User user = userOptional.get();

        if (!user.isPhoneVerified()) {
            return;
        }

        OffsetDateTime now =
                OffsetDateTime.now(ZoneOffset.UTC);

        // Tìm OTP PASSWORD_RESET mới nhất
        var latestOtp = otpRepository
                .findTopByUser_IdAndPurposeOrderByCreatedAtDesc(
                        user.getId(),
                        PASSWORD_RESET
                );

        // Kiểm tra thời gian chờ gửi lại
        if (latestOtp.isPresent()) {

            OffsetDateTime nextAllowedTime =
                    latestOtp.get()
                            .getCreatedAt()
                            .plusSeconds(RESEND_COOLDOWN_SECONDS);

            if (now.isBefore(nextAllowedTime)) {
                return;
            }
        }

        String otp = String.format(
                Locale.ROOT,
                "%06d",
                secureRandom.nextInt(OTP_LENGTH_RANGE)
        );

        OtpChallenge challenge = new OtpChallenge();

        challenge.setUser(user);
        challenge.setPhoneNumber(user.getPhoneNumber());
        challenge.setPurpose(PASSWORD_RESET);
        challenge.setOtpHash(otpEncoder.encode(otp));
        challenge.setAttemptCount(0);

        challenge.setExpiresAt(
                now.plusMinutes(OTP_EXPIRY_MINUTES)
        );

        otpRepository.save(challenge);

        // Gửi OTP sau khi transaction commit
        String phoneNumber = user.getPhoneNumber();

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCommit() {
                        otpSender.send(phoneNumber, otp);
                    }
                }
        );
    }

    @Transactional
    public OtpVerificationResult verifyRegistrationOtp(
            VerifyOtpRequest request
    ) {

        var userOptional = userRepository
                .findByPhoneNumberForUpdate(request.phoneNumber());

        if (userOptional.isEmpty()) {
            return OtpVerificationResult.INVALID;
        }

        User user = userOptional.get();

        if (user.isPhoneVerified()) {
            return OtpVerificationResult.ALREADY_VERIFIED;
        }

        var challengeOptional = otpRepository
                .findTopByUser_IdAndPurposeOrderByCreatedAtDesc(
                        user.getId(),
                        REGISTER
                );

        if (challengeOptional.isEmpty()) {
            return OtpVerificationResult.INVALID;
        }

        OtpChallenge challenge = challengeOptional.get();

        OffsetDateTime now =
                OffsetDateTime.now(ZoneOffset.UTC);

        if (challenge.getVerifiedAt() != null) {
            return OtpVerificationResult.INVALID;
        }

        if (!challenge.getExpiresAt().isAfter(now)) {
            return OtpVerificationResult.EXPIRED;
        }

        if (challenge.getAttemptCount() >= MAX_ATTEMPTS) {
            return OtpVerificationResult.TOO_MANY_ATTEMPTS;
        }

        if (!otpEncoder.matches(
                request.otp(),
                challenge.getOtpHash()
        )) {

            challenge.setAttemptCount(
                    challenge.getAttemptCount() + 1
            );

            if (challenge.getAttemptCount() >= MAX_ATTEMPTS) {
                return OtpVerificationResult.TOO_MANY_ATTEMPTS;
            }

            return OtpVerificationResult.INVALID;
        }

        challenge.setVerifiedAt(now);
        user.setPhoneVerified(true);

        return OtpVerificationResult.VERIFIED;
    }

    public enum OtpVerificationResult {
        VERIFIED,
        INVALID,
        EXPIRED,
        TOO_MANY_ATTEMPTS,
        ALREADY_VERIFIED
    }
}
