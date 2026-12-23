package com.example.demo.service.passkey;

import com.example.demo.dto.AuthDTO.LoginResponse;
import com.example.demo.dto.PasskeyDTO.PasskeyInfo;
import com.example.demo.dto.PasskeyDTO.PasskeyOptionsResponse;
import com.example.demo.entity.PasskeyCredential;
import com.example.demo.entity.User;
import com.example.demo.exception.AppException;
import com.example.demo.exception.ErrorCode;
import com.example.demo.repository.JpaCredentialRepository;
import com.example.demo.repository.PasskeyCredentialRepository;
import com.example.demo.repository.UserRepository;
import com.example.demo.service.session.AuthSessionService;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yubico.webauthn.AssertionRequest;
import com.yubico.webauthn.AssertionResult;
import com.yubico.webauthn.FinishAssertionOptions;
import com.yubico.webauthn.FinishRegistrationOptions;
import com.yubico.webauthn.RegistrationResult;
import com.yubico.webauthn.RelyingParty;
import com.yubico.webauthn.StartAssertionOptions;
import com.yubico.webauthn.StartRegistrationOptions;
import com.yubico.webauthn.data.AuthenticatorAssertionResponse;
import com.yubico.webauthn.data.AuthenticatorAttestationResponse;
import com.yubico.webauthn.data.AuthenticatorSelectionCriteria;
import com.yubico.webauthn.data.AuthenticatorTransport;
import com.yubico.webauthn.data.ByteArray;
import com.yubico.webauthn.data.ClientAssertionExtensionOutputs;
import com.yubico.webauthn.data.ClientRegistrationExtensionOutputs;
import com.yubico.webauthn.data.PublicKeyCredential;
import com.yubico.webauthn.data.PublicKeyCredentialCreationOptions;
import com.yubico.webauthn.data.PublicKeyCredentialDescriptor;
import com.yubico.webauthn.data.ResidentKeyRequirement;
import com.yubico.webauthn.data.UserIdentity;
import com.yubico.webauthn.data.UserVerificationRequirement;
import com.yubico.webauthn.exception.AssertionFailedException;
import com.yubico.webauthn.exception.RegistrationFailedException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Dang nhap bang ma khoa (passkey / WebAuthn) cho app Android.
 *
 * <p>Dung thu vien Yubico {@code webauthn-server-core} de kiem tra chu ky,
 * challenge, rpId hash, origin va bo dem chu ky. Lop nay chi lo phan ghep:
 * luu credential, kho challenge dung mot lan, va cap phien StudyY.
 *
 * <p>"Username" ma Yubico dung ben trong chinh la id nguoi dung (dang chuoi),
 * on dinh va khong lo so dien thoai / email cho authenticator.
 *
 * <p>Khi {@code app.passkey.rp-id} de trong, moi thao tac nem
 * {@link ErrorCode#PASSKEY_NOT_CONFIGURED} (503).
 */
@Service
public class PasskeyService {

    private static final Logger log = LoggerFactory.getLogger(PasskeyService.class);

    /** Moi nguoi dung duoc giu toi da bay nhieu ma khoa. */
    static final int MAX_PASSKEYS_PER_USER = 10;

    private static final SecureRandom RANDOM = new SecureRandom();

    /** Jackson 2 (cung phien ban voi thu vien Yubico), khac voi tools.jackson cua Spring. */
    private static final ObjectMapper JSON = new ObjectMapper();

    private final PasskeyCredentialRepository passkeyRepository;
    private final UserRepository userRepository;
    private final AuthSessionService sessionService;
    private final PasskeyChallengeStore challengeStore;

    /** null khi chua cau hinh rp-id. */
    private final RelyingParty relyingParty;

    public PasskeyService(
            PasskeyCredentialRepository passkeyRepository,
            UserRepository userRepository,
            AuthSessionService sessionService,
            PasskeyChallengeStore challengeStore,
            Optional<RelyingParty> relyingParty
    ) {
        this.passkeyRepository = passkeyRepository;
        this.userRepository = userRepository;
        this.sessionService = sessionService;
        this.challengeStore = challengeStore;
        this.relyingParty = relyingParty.orElse(null);
    }

    // ------------------------------------------------------------------
    // Dang ky ma khoa (da dang nhap)
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public PasskeyOptionsResponse startRegistration(Long userId) {

        RelyingParty rp = requireRelyingParty();

        User user = loadActiveUser(userId);

        List<PasskeyCredential> existing =
                passkeyRepository.findAllByUser_IdOrderByCreatedAtDesc(userId);

        if (existing.size() >= MAX_PASSKEYS_PER_USER) {
            throw new IllegalArgumentException(
                    "Bạn đã đạt số lượng mã khóa tối đa. Hãy xóa bớt mã khóa cũ"
            );
        }

        // Dung lai user handle da co de moi ma khoa cua cung mot nguoi
        // dung gan voi cung mot "tai khoan" tren authenticator.
        ByteArray userHandle = existing.isEmpty()
                ? randomHandle()
                : JpaCredentialRepository.decode(existing.get(0).getUserHandle());

        UserIdentity identity = UserIdentity.builder()
                .name(accountName(user))
                .displayName(displayName(user))
                .id(userHandle)
                .build();

        PublicKeyCredentialCreationOptions options = rp.startRegistration(
                StartRegistrationOptions.builder()
                        .user(identity)
                        .authenticatorSelection(
                                AuthenticatorSelectionCriteria.builder()
                                        .residentKey(ResidentKeyRequirement.REQUIRED)
                                        .userVerification(UserVerificationRequirement.REQUIRED)
                                        .build()
                        )
                        .build()
        );

        // Yubico tra cuu excludeCredentials theo identity.name, con kho cua
        // ta dung id nguoi dung, nen dat tuong minh o day.
        Set<PublicKeyCredentialDescriptor> exclude = existing.stream()
                .map(JpaCredentialRepository::toDescriptor)
                .collect(Collectors.toSet());

        options = options.toBuilder().excludeCredentials(exclude).build();

        String requestId = challengeStore.put(
                PasskeyChallengeStore.Kind.REGISTRATION,
                userId,
                options
        );

        return new PasskeyOptionsResponse(requestId, toJson(options));
    }

    @Transactional
    public PasskeyInfo finishRegistration(
            Long userId,
            String requestId,
            String credentialJson,
            String name
    ) {

        RelyingParty rp = requireRelyingParty();

        // take() xoa challenge ngay: sai thi phai xin options moi.
        PublicKeyCredentialCreationOptions options = challengeStore
                .take(
                        requestId,
                        PasskeyChallengeStore.Kind.REGISTRATION,
                        userId,
                        PublicKeyCredentialCreationOptions.class
                )
                .orElseThrow(() -> new IllegalArgumentException(
                        "Yêu cầu tạo mã khóa đã hết hạn. Vui lòng thử lại"
                ));

        User user = loadActiveUser(userId);

        if (passkeyRepository.countByUser_Id(userId) >= MAX_PASSKEYS_PER_USER) {
            throw new IllegalArgumentException(
                    "Bạn đã đạt số lượng mã khóa tối đa. Hãy xóa bớt mã khóa cũ"
            );
        }

        PublicKeyCredential<
                AuthenticatorAttestationResponse,
                ClientRegistrationExtensionOutputs> credential;
        RegistrationResult result;

        try {
            credential = PublicKeyCredential.parseRegistrationResponseJson(credentialJson);

            result = rp.finishRegistration(
                    FinishRegistrationOptions.builder()
                            .request(options)
                            .response(credential)
                            .build()
            );
        } catch (IOException | RegistrationFailedException | RuntimeException e) {
            log.info("Passkey registration rejected: {}", e.toString());
            throw new IllegalArgumentException("Mã khóa không hợp lệ hoặc không được chấp nhận");
        }

        PasskeyCredential row = new PasskeyCredential();
        row.setUser(user);
        row.setCredentialId(result.getKeyId().getId().getBase64Url());
        row.setUserHandle(options.getUser().getId().getBase64Url());
        row.setPublicKeyCose(result.getPublicKeyCose().getBytes());
        row.setSignCount(result.getSignatureCount());
        row.setTransports(joinTransports(credential.getResponse().getTransports()));
        row.setName(resolveName(name, userId));

        PasskeyCredential saved = passkeyRepository.save(row);

        return toInfo(saved);
    }

    // ------------------------------------------------------------------
    // Dang nhap bang ma khoa (chua co token)
    // ------------------------------------------------------------------

    public PasskeyOptionsResponse startLogin() {

        RelyingParty rp = requireRelyingParty();

        // Khong truyen username: authenticator tu chon ma khoa kham pha duoc
        // (discoverable credential) cua rpId nay.
        AssertionRequest request = rp.startAssertion(
                StartAssertionOptions.builder()
                        .userVerification(UserVerificationRequirement.REQUIRED)
                        .build()
        );

        String requestId = challengeStore.put(
                PasskeyChallengeStore.Kind.AUTHENTICATION,
                null,
                request
        );

        try {
            return new PasskeyOptionsResponse(
                    requestId,
                    unwrapPublicKey(request.toCredentialsGetJson())
            );
        } catch (IOException e) {
            throw new IllegalStateException("Cannot serialize passkey request options", e);
        }
    }

    @Transactional
    public LoginResponse finishLogin(String requestId, String credentialJson) {

        RelyingParty rp = requireRelyingParty();

        AssertionRequest request = challengeStore
                .take(
                        requestId,
                        PasskeyChallengeStore.Kind.AUTHENTICATION,
                        null,
                        AssertionRequest.class
                )
                .orElseThrow(() -> new IllegalArgumentException(
                        "Yêu cầu đăng nhập đã hết hạn. Vui lòng thử lại"
                ));

        AssertionResult result;

        try {
            PublicKeyCredential<
                    AuthenticatorAssertionResponse,
                    ClientAssertionExtensionOutputs> credential =
                    PublicKeyCredential.parseAssertionResponseJson(credentialJson);

            result = rp.finishAssertion(
                    FinishAssertionOptions.builder()
                            .request(request)
                            .response(credential)
                            .build()
            );
        } catch (IOException | AssertionFailedException | RuntimeException e) {
            log.info("Passkey assertion rejected: {}", e.toString());
            throw new AppException(ErrorCode.INVALID_CREDENTIALS, "Mã khóa không hợp lệ");
        }

        if (!result.isSuccess()) {
            throw new AppException(ErrorCode.INVALID_CREDENTIALS, "Mã khóa không hợp lệ");
        }

        PasskeyCredential row = passkeyRepository
                .findByCredentialId(result.getCredentialId().getBase64Url())
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_CREDENTIALS, "Mã khóa không hợp lệ"));

        User user = row.getUser();

        if (user.isLocked()) {
            throw new AppException(ErrorCode.ACCOUNT_LOCKED,
                    "Tài khoản đã bị khóa. Vui lòng liên hệ quản trị viên."
            );
        }

        if (!user.isPhoneVerified()) {
            throw new AppException(ErrorCode.PHONE_NOT_VERIFIED, "Số điện thoại chưa được xác minh");
        }

        row.setSignCount(result.getSignatureCount());
        row.setLastUsedAt(OffsetDateTime.now(ZoneOffset.UTC));
        passkeyRepository.save(row);

        return sessionService.createSession(user);
    }

    // ------------------------------------------------------------------
    // Quan ly ma khoa cua chinh minh
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<PasskeyInfo> list(Long userId) {
        return passkeyRepository.findAllByUser_IdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toInfo)
                .toList();
    }

    @Transactional
    public void delete(Long userId, Long passkeyId) {

        PasskeyCredential row = passkeyRepository
                .findByIdAndUser_Id(passkeyId, userId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy mã khóa"));

        passkeyRepository.delete(row);
    }

    // ------------------------------------------------------------------
    // Ho tro
    // ------------------------------------------------------------------

    private RelyingParty requireRelyingParty() {
        if (relyingParty == null) {
            throw new AppException(ErrorCode.PASSKEY_NOT_CONFIGURED,
                    "Máy chủ chưa cấu hình đăng nhập bằng mã khóa"
            );
        }
        return relyingParty;
    }

    private User loadActiveUser(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Tài khoản không hợp lệ"));

        if (user.isLocked()) {
            throw new AppException(ErrorCode.ACCOUNT_LOCKED,
                    "Tài khoản đã bị khóa. Vui lòng liên hệ quản trị viên."
            );
        }

        return user;
    }

    private static ByteArray randomHandle() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return new ByteArray(bytes);
    }

    private static String accountName(User user) {
        if (user.getEmail() != null && !user.getEmail().isBlank()) {
            return user.getEmail();
        }
        if (user.getPhoneNumber() != null && !user.getPhoneNumber().isBlank()) {
            return user.getPhoneNumber();
        }
        return "user-" + user.getId();
    }

    private static String displayName(User user) {
        String full = ((user.getLastName() == null ? "" : user.getLastName())
                + " "
                + (user.getFirstName() == null ? "" : user.getFirstName())).trim();
        return full.isEmpty() ? accountName(user) : full;
    }

    private String resolveName(String requested, Long userId) {
        if (requested != null && !requested.isBlank()) {
            String trimmed = requested.trim();
            return trimmed.length() > 100 ? trimmed.substring(0, 100) : trimmed;
        }
        return "Mã khóa " + (passkeyRepository.countByUser_Id(userId) + 1);
    }

    private static String joinTransports(Set<AuthenticatorTransport> transports) {
        if (transports == null || transports.isEmpty()) {
            return null;
        }
        return transports.stream()
                .map(AuthenticatorTransport::getId)
                .collect(Collectors.joining(","));
    }

    private PasskeyInfo toInfo(PasskeyCredential row) {
        return new PasskeyInfo(
                row.getId(),
                row.getName(),
                row.getCreatedAt(),
                row.getLastUsedAt()
        );
    }

    /**
     * Yubico boc options trong {"publicKey": ...} cho navigator.credentials
     * cua trinh duyet. Credential Manager tren Android nhan thang noi dung
     * ben trong, nen bo lop boc di.
     */
    private static String unwrapPublicKey(String credentialsJson) throws IOException {
        JsonNode root = JSON.readTree(credentialsJson);
        JsonNode inner = root.get("publicKey");
        return (inner == null ? root : inner).toString();
    }

    private static String toJson(PublicKeyCredentialCreationOptions options) {
        try {
            return unwrapPublicKey(options.toCredentialsCreateJson());
        } catch (IOException e) {
            throw new IllegalStateException("Cannot serialize passkey creation options", e);
        }
    }
}
