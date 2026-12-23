package com.example.demo.service.session;

import com.example.demo.dto.AuthDTO.LoginResponse;
import com.example.demo.dto.AuthDTO.RefreshRequest;
import com.example.demo.entity.AuthSession;
import com.example.demo.entity.User;
import com.example.demo.exception.AppException;
import com.example.demo.exception.ErrorCode;
import com.example.demo.repository.AuthSessionRepository;
import com.example.demo.service.JwtService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Service
public class AuthSessionService {

    private final JwtService jwtService;
    private final AuthSessionRepository authSessionRepository;
    private final RefreshTokenService refreshTokenService;

    public AuthSessionService(
            JwtService jwtService,
            AuthSessionRepository authSessionRepository,
            RefreshTokenService refreshTokenService
    ) {
        this.jwtService = jwtService;
        this.authSessionRepository = authSessionRepository;
        this.refreshTokenService = refreshTokenService;
    }

    public boolean isValid(Long sessionId, Long userId) {
        return authSessionRepository.existsByIdAndUser_IdAndRevokedAtIsNullAndExpiresAtAfter(
                sessionId, userId, OffsetDateTime.now(ZoneOffset.UTC));
    }

    /**
     * Tao phien dang nhap + cap token cho mot tai khoan da duoc
     * xac thuc bang bat ky cach nao (mat khau hoac Google).
     */
    @Transactional
    public LoginResponse createSession(User user) {

        OffsetDateTime now =
                OffsetDateTime.now(ZoneOffset.UTC);

        String refreshToken =
                refreshTokenService.generateRefreshToken();

        String tokenHash =
                refreshTokenService.hashRefreshToken(refreshToken);

        AuthSession session = new AuthSession();
        session.setUser(user);
        session.setRefreshTokenHash(tokenHash);
        session.setExpiresAt(now.plusDays(7));

        AuthSession savedSession =
                authSessionRepository.save(session);

        String accessToken =
                jwtService.generateAccessToken(
                        user,
                        savedSession.getId()
                );

        return new LoginResponse(
                accessToken,
                refreshToken,
                "Bearer",
                900
        );
    }

    @Transactional
    public LoginResponse refresh(RefreshRequest request) {

        String tokenHash = refreshTokenService
                .hashRefreshToken(request.refreshToken());

        AuthSession session = authSessionRepository
                .findByRefreshTokenHash(tokenHash)
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_REFRESH_TOKEN,
                        "Refresh Token không hợp lệ hoặc đã hết hạn"
                ));

        OffsetDateTime now =
                OffsetDateTime.now(ZoneOffset.UTC);

        // Kiểm tra khóa TRƯỚC: khóa tài khoản thu hồi mọi phiên, nên nếu kiểm sau thì
        // người bị khóa chỉ nhận "phiên hết hạn" và app không biết để hiện màn hình bị khóa.
        if (session.getUser().isLocked()) {
            throw new AppException(ErrorCode.ACCOUNT_LOCKED,
                    "Tài khoản đã bị khóa. Vui lòng liên hệ quản trị viên."
            );
        }

        if (session.getRevokedAt() != null
                || !now.isBefore(session.getExpiresAt())) {

            throw new AppException(ErrorCode.INVALID_REFRESH_TOKEN,
                    "Refresh Token không hợp lệ hoặc đã hết hạn"
            );
        }

        OffsetDateTime newExpiration = now.plusDays(7);
        String newRefreshToken =
                refreshTokenService.generateRefreshToken();

        session.setRefreshTokenHash(
                refreshTokenService.hashRefreshToken(newRefreshToken)
        );
        session.setExpiresAt(newExpiration);

        authSessionRepository.save(session);

        //  Cấp Access Token mới
        String newAccessToken =
                jwtService.generateAccessToken(
                        session.getUser(),
                        session.getId()
                );

        return new LoginResponse(
                newAccessToken,
                newRefreshToken,
                "Bearer",
                900
        );
    }

    @Transactional
    public void logout(RefreshRequest request) {

        String tokenHash = refreshTokenService
                .hashRefreshToken(request.refreshToken());

        AuthSession session = authSessionRepository
                .findByRefreshTokenHash(tokenHash)
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_REFRESH_TOKEN,
                        "Refresh Token không hợp lệ hoặc đã hết hạn"
                ));

        OffsetDateTime now =
                OffsetDateTime.now(ZoneOffset.UTC);

        if (session.getRevokedAt() != null
                || !now.isBefore(session.getExpiresAt())) {

            throw new AppException(ErrorCode.INVALID_REFRESH_TOKEN,
                    "Refresh Token không hợp lệ hoặc đã hết hạn"
            );
        }

        session.setRevokedAt(now);
    }
}
