package com.example.demo.service.user;

import com.example.demo.dto.UserDTO.DeleteAccountRequest;
import com.example.demo.dto.UserDTO.UpdateProfileRequest;
import com.example.demo.dto.UserDTO.UserProfileResponse;
import com.example.demo.entity.User;
import com.example.demo.repository.AuthSessionRepository;
import com.example.demo.repository.PasskeyCredentialRepository;
import com.example.demo.repository.RecoveryCodeRepository;
import com.example.demo.repository.UserAvatarRepository;
import com.example.demo.repository.UserRepository;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final AuthSessionRepository authSessionRepository;
    private final RecoveryCodeRepository recoveryCodeRepository;
    private final PasskeyCredentialRepository passkeyCredentialRepository;
    private final UserAvatarRepository userAvatarRepository;

    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    public UserService(
            UserRepository userRepository,
            AuthSessionRepository authSessionRepository,
            RecoveryCodeRepository recoveryCodeRepository,
            PasskeyCredentialRepository passkeyCredentialRepository,
            UserAvatarRepository userAvatarRepository
    ) {
        this.userAvatarRepository = userAvatarRepository;
        this.userRepository = userRepository;
        this.authSessionRepository = authSessionRepository;
        this.recoveryCodeRepository = recoveryCodeRepository;
        this.passkeyCredentialRepository = passkeyCredentialRepository;
    }

    /**
     * Thong tin ho so cho man hinh Profile cua app.
     */
    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(Long userId) {

        User user = userRepository
                .findById(userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Tài khoản không hợp lệ"
                ));

        return new UserProfileResponse(
                user.getId(),
                user.getPhoneNumber(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.isPhoneVerified(),
                user.isTotpEnabled(),
                user.getPasswordHash() != null,
                user.getGoogleSub() != null,
                userAvatarRepository.findUpdatedAtByUserId(userId)
                        .map(t -> t.toInstant().toEpochMilli()).orElse(null),
                user.getAvatarUrl()
        );
    }

    /**
     * Sua ho va ten ({@code PUT /api/v1/users/me}).
     *
     * <p>Chi hai truong nay: so dien thoai va email la dinh danh dang nhap
     * (doi phai xac minh lai), mat khau co endpoint rieng.
     *
     * <p>Trim truoc khi luu de ten nhap tu ban phim khong mang khoang trang
     * thua vao DB. Backend cho phep chuoi rong vi tai khoan Google co the
     * chua co ten.
     *
     * @return ho so sau khi sua, cung hinh dang voi {@code GET /auth/me}
     */
    @Transactional
    public UserProfileResponse updateProfile(
            Long userId,
            UpdateProfileRequest request
    ) {

        User user = userRepository
                .findById(userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Tài khoản không hợp lệ"
                ));

        user.setLastName(normalizeName(request.lastName()));
        user.setFirstName(normalizeName(request.firstName()));

        userRepository.save(user);

        return getProfile(userId);
    }

    /**
     * Chuan hoa ten: trim va gop khoang trang lien tiep.
     *
     * <p>{@code null} thanh chuoi rong — entity khai bao {@code NOT NULL}.
     */
    private static String normalizeName(String value) {

        if (value == null) {
            return "";
        }

        return value.trim().replaceAll("\\s+", " ");
    }

    @Transactional
    public void deleteAccount(
            Long userId,
            DeleteAccountRequest request
    ) {

        // Tìm và khóa tài khoản
        User user = userRepository
                .findByIdForUpdate(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Tài khoản không hợp lệ"
                        )
                );

        // Tai khoan tao bang Google co the chua dat mat khau
        // (password_hash = NULL). Khi do khong co gi de doi chieu va
        // phien hien tai da du tham quyen (giong buoc dat mat khau lan
        // dau o /auth/password/change).
        if (user.getPasswordHash() != null
                && !passwordEncoder.matches(
                        request.password(),
                        user.getPasswordHash()
                )) {
            throw new IllegalArgumentException(
                    "Mật khẩu xác nhận không chính xác"
            );
        }

        // Xóa tường minh theo thứ tự phụ thuộc để không phụ thuộc
        // vào ON DELETE CASCADE của từng loại database.
        authSessionRepository.deleteAllByUserId(userId);
        recoveryCodeRepository.deleteAllByUser_Id(userId);
        passkeyCredentialRepository.deleteAllByUser_Id(userId);
        userAvatarRepository.deleteById(userId);

        userRepository.delete(user);

        // Thực thi DELETE trong transaction
        userRepository.flush();
    }
}