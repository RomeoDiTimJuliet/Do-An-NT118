package com.example.demo.service.user;

import com.example.demo.common.Emails;
import com.example.demo.dto.UserDTO.UserProfileResponse;
import com.example.demo.entity.User;
import com.example.demo.exception.AppException.EmailAlreadyUsedException;
import com.example.demo.exception.AppException.TooManyAttemptsException;
import com.example.demo.exception.AppException;
import com.example.demo.exception.ErrorCode;
import com.example.demo.repository.AuthSessionRepository;
import com.example.demo.repository.UserRepository;
import com.example.demo.service.google.GoogleTokenVerifier;
import com.example.demo.service.totp.TotpService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.regex.Pattern;

/**
 * "Tai khoan lien ket" trong ho so: doi so dien thoai (can TOTP) va lien ket
 * Google (chi lam duoc mot lan, khong doi duoc nua).
 */
@Service
public class LinkedAccountService {

    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^0[35789]\\d{8}$");

    private final UserRepository userRepository;
    private final TotpService totpService;
    private final GoogleTokenVerifier tokenVerifier;
    private final UserService userService;
    private final AuthSessionRepository authSessionRepository;

    public LinkedAccountService(
            UserRepository userRepository,
            TotpService totpService,
            GoogleTokenVerifier tokenVerifier,
            AuthSessionRepository authSessionRepository,
            UserService userService
    ) {
        this.userRepository = userRepository;
        this.totpService = totpService;
        this.tokenVerifier = tokenVerifier;
        this.userService = userService;
        this.authSessionRepository = authSessionRepository;
    }

    /**
     * Doi so dien thoai. Ma sai phai duoc ghi vao bo dem that bai, nen cac
     * ngoai le o day khong lam rollback giao dich.
     */
    @Transactional(noRollbackFor = {
            IllegalArgumentException.class,
            EmailAlreadyUsedException.class,
            TooManyAttemptsException.class
    })
    public UserProfileResponse changePhone(
            Long userId, String newPhone, String code
    ) {

        User user = userRepository
                .findByIdForUpdate(userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Tài khoản không hợp lệ"));

        String phone = newPhone == null ? "" : newPhone.trim();

        if (!PHONE_PATTERN.matcher(phone).matches()) {
            throw new IllegalArgumentException(
                    "Số điện thoại không hợp lệ");
        }

        if (!user.isTotpEnabled() || user.getTotpSecret() == null) {
            throw new IllegalArgumentException(
                    "Bạn cần bật xác thực hai lớp (TOTP) trước");
        }

        if (totpService.isLocked(user)) {
            throw new TooManyAttemptsException(
                    "Nhập sai quá nhiều lần. Vui lòng thử lại sau");
        }

        Long step = totpService.verifyCode(user.getTotpSecret(), code);

        if (step == null || totpService.isReplay(user, step)) {
            boolean locked = totpService.recordFailure(user);
            userRepository.saveAndFlush(user);

            if (locked) {
                throw new TooManyAttemptsException(
                        "Nhập sai quá nhiều lần. Vui lòng thử lại sau");
            }

            throw new IllegalArgumentException("Mã xác thực không đúng");
        }

        totpService.markUsed(user, step);
        totpService.clearFailures(user);

        if (phone.equals(user.getPhoneNumber())) {
            userRepository.saveAndFlush(user);
            throw new IllegalArgumentException(
                    "Số điện thoại mới trùng số hiện tại");
        }

        if (userRepository.findByPhoneNumber(phone).isPresent()) {
            userRepository.saveAndFlush(user);
            throw new EmailAlreadyUsedException(
                    "Số điện thoại này đã được dùng bởi tài khoản khác");
        }

        user.setPhoneNumber(phone);

        // So dien thoai la dinh danh dang nhap: doi xong thi moi phien
        // (ke ca access token dang dung) phai dang nhap lai.
        authSessionRepository.revokeAllActiveSessionsForUser(
                userId, OffsetDateTime.now(ZoneOffset.UTC));
        userRepository.saveAndFlush(user);

        return userService.getProfile(userId);
    }

    /**
     * Lien ket Google voi tai khoan dang dang nhap. Da lien ket thi khong
     * cho doi sang tai khoan Google khac.
     */
    @Transactional
    public UserProfileResponse linkGoogle(Long userId, String idToken) {

        User user = userRepository
                .findByIdForUpdate(userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Tài khoản không hợp lệ"));

        if (user.getGoogleSub() != null) {
            throw new EmailAlreadyUsedException(
                    "Tài khoản đã liên kết Google, không thể thay đổi");
        }

        GoogleTokenVerifier.GoogleIdentity identity =
                tokenVerifier.verify(idToken);

        if (!identity.emailVerified()) {
            throw new AppException(ErrorCode.INVALID_GOOGLE_TOKEN,
                    "Email Google chưa được xác minh");
        }

        String googleEmail = Emails.normalize(identity.email());

        if (userRepository.findByGoogleSub(identity.subject()).isPresent()) {
            throw new EmailAlreadyUsedException(
                    "Tài khoản Google này đã liên kết với tài khoản khác");
        }

        boolean needEmail = user.getEmail() == null
                || user.getEmail().isBlank();

        if (needEmail && googleEmail != null) {
            boolean taken = userRepository
                    .findByEmailIgnoreCase(googleEmail)
                    .filter(other -> !other.getId().equals(userId))
                    .isPresent();

            if (taken) {
                throw new EmailAlreadyUsedException(
                        "Email Google này đã thuộc tài khoản khác");
            }

            user.setEmail(googleEmail);
        }

        user.setGoogleSub(identity.subject());

        if (user.getAvatarUrl() == null || user.getAvatarUrl().isBlank()) {
            user.setAvatarUrl(identity.pictureUrl());
        }

        userRepository.saveAndFlush(user);

        return userService.getProfile(userId);
    }
}
