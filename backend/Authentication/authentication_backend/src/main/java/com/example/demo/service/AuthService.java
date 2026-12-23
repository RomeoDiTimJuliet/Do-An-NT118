package com.example.demo.service;

import com.example.demo.common.Emails;
import com.example.demo.dto.AuthDTO.LoginRequest;
import com.example.demo.dto.AuthDTO.LoginResponse;
import com.example.demo.dto.AuthDTO.RegisterRequest;
import com.example.demo.dto.AuthDTO.RegisterResponse;
import com.example.demo.entity.User;
import com.example.demo.exception.AppException;
import com.example.demo.exception.ErrorCode;
import com.example.demo.repository.UserRepository;
import com.example.demo.service.session.AuthSessionService;
import com.example.demo.service.totp.TotpEnrollmentService;
import com.example.demo.service.totp.TotpService;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final AuthSessionService sessionService;
    private final TotpService totpService;
    private final TotpEnrollmentService totpEnrollmentService;

    public AuthService(
            UserRepository userRepository,
            AuthSessionService sessionService,
            TotpService totpService,
            TotpEnrollmentService totpEnrollmentService
    ) {
        this.userRepository = userRepository;
        this.sessionService = sessionService;
        this.totpService = totpService;
        this.totpEnrollmentService = totpEnrollmentService;

        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request) {

        if (!request.acceptedTerms()) {
            throw new IllegalArgumentException(
                    "Bạn chưa chấp nhận điều khoản sử dụng"
            );
        }

        if (!request.password().equals(request.confirmPassword())) {
            throw new IllegalArgumentException(
                    "Mật khẩu xác nhận không khớp"
            );
        }

        // Kiểm tra giới hạn 72 byte của BCrypt
        int passwordBytes = request.password()
                .getBytes(StandardCharsets.UTF_8).length;

        if (passwordBytes > 72) {
            throw new IllegalArgumentException(
                    "Mật khẩu vượt quá 72 byte"
            );
        }

        String email = Emails.normalize(request.email());

        if (!Emails.isValid(email)) {
            throw new IllegalArgumentException("Email không hợp lệ");
        }

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException(
                    "Email đã được đăng ký"
            );
        }

        if (userRepository.existsByPhoneNumber(request.phoneNumber())) {
            throw new IllegalArgumentException(
                    "Số điện thoại đã được đăng ký"
            );
        }

        User user = new User();

        user.setLastName(request.lastName());
        user.setFirstName(request.firstName());
        user.setPhoneNumber(request.phoneNumber());
        user.setEmail(email);
        user.setPhoneVerified(false);

        String hashedPassword =
                passwordEncoder.encode(request.password());

        user.setPasswordHash(hashedPassword);

        // Sinh secret TOTP ngay khi dang ky de app quet QR.
        // Tai khoan chi duoc coi la da xac minh sau khi
        // POST /auth/totp/confirm thanh cong.
        String totpSecret = totpService.generateSecret();
        user.setTotpSecret(totpSecret);
        user.setTotpEnabled(false);

        // saveAndFlush de rang buoc UNIQUE (phone_number, lower(email))
        // duoc kiem tra ngay trong transaction nay, thay vi luc commit.
        User savedUser;

        try {
            savedUser = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            // Hai request dong thoi cung email / so dien thoai: request
            // den sau bi rang buoc DB tu choi. Tra 400 thay vi 500.
            throw new IllegalArgumentException(
                    "Email hoặc số điện thoại đã được đăng ký"
            );
        }

        return new RegisterResponse(
                savedUser.getId(),
                savedUser.getPhoneNumber(),
                savedUser.getEmail(),
                savedUser.isPhoneVerified(),
                true,
                totpEnrollmentService.toSetupResponse(
                        savedUser,
                        totpSecret
                )
        );
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {

        // Xác thực thông tin đăng nhập
        User user = validateLoginCredentials(request);

        return sessionService.createSession(user);
    }

    private User validateLoginCredentials(LoginRequest request) {

        String identifier = Emails.normalize(request.resolvedIdentifier());

        if (identifier == null || identifier.isEmpty()) {
            throw new IllegalArgumentException(
                    "Vui lòng nhập số điện thoại hoặc email"
            );
        }

        // Phan giai dinh danh: co '@' -> email, nguoc lai -> so dien thoai.
        // Chi tiet nao sai deu tra cung mot thong bao de khong lo
        // tai khoan nao co ton tai.
        Optional<User> found;

        if (Emails.looksLikeEmail(identifier)) {
            found = userRepository.findByEmailIgnoreCase(identifier);
        } else {
            found = userRepository.findByPhoneNumber(identifier);
        }

        User user = found.orElseThrow(() ->
                new AppException(ErrorCode.INVALID_CREDENTIALS,
                        "Số điện thoại/email hoặc mật khẩu không chính xác"
                )
        );

        if (request.password()
                .getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new AppException(ErrorCode.INVALID_CREDENTIALS,
                    "Số điện thoại/email hoặc mật khẩu không chính xác"
            );
        }

        // Tai khoan tao bang Google co the chua dat mat khau.
        // Khong duoc de BCrypt nem IllegalArgumentException (-> 500),
        // va cung khong duoc tiet lo tai khoan do co ton tai hay khong.
        if (user.getPasswordHash() == null
                || !passwordEncoder.matches(
                        request.password(),
                        user.getPasswordHash()
                )) {
            throw new AppException(ErrorCode.INVALID_CREDENTIALS,
                    "Số điện thoại/email hoặc mật khẩu không chính xác"
            );
        }

        if (user.isLocked()) {
            throw new AppException(ErrorCode.ACCOUNT_LOCKED,
                    "Tài khoản đã bị khóa. Vui lòng liên hệ quản trị viên."
            );
        }

        if (!user.isPhoneVerified()) {
            throw new AppException(ErrorCode.PHONE_NOT_VERIFIED,
                    "Số điện thoại chưa được xác minh"
            );
        }

        return user;
    }
}
