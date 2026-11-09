package com.doan.studyy.data.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.doan.studyy.core.network.GsonFactory;

import org.junit.Test;

import java.util.List;

/**
 * Kiem tra Gson map dung du lieu backend tra ve (xem {@code docs/API.md} muc 3.1).
 *
 * <p>Dung chinh {@link GsonFactory#get()} thay vi {@code new Gson()} de test
 * kiem tra dung cau hinh ma app dung — neu ai bat {@code serializeNulls()}
 * hoac doi naming policy, test nay se bat duoc.
 */
public class AuthModelsTest {

    private static <T> T parse(String json, Class<T> type) {
        return GsonFactory.get().fromJson(json, type);
    }

    // ------------------------------------------------------------ AuthSession

    @Test
    public void authSessionReadsLoginResponse() {
        AuthSession session = parse("{\"accessToken\":\"eyJhbGciOiJIUzI1NiIs\","
                + "\"refreshToken\":\"9f1c2d\",\"tokenType\":\"Bearer\","
                + "\"expiresInSeconds\":900}", AuthSession.class);

        assertEquals("eyJhbGciOiJIUzI1NiIs", session.getAccessToken());
        assertEquals("9f1c2d", session.getRefreshToken());
        assertEquals("Bearer", session.getTokenType());
        assertEquals(900L, session.getExpiresInSeconds());
        assertFalse(session.isEmpty());
    }

    @Test
    public void authSessionDefaultsToBearerAndFifteenMinutes() {
        AuthSession session = parse("{\"accessToken\":\"a\",\"refreshToken\":\"b\"}",
                AuthSession.class);

        assertEquals("Bearer", session.getTokenType());
        assertEquals(900L, session.getExpiresInSeconds());
    }

    @Test
    public void emptySessionIsDetectable() {
        assertTrue(parse("{}", AuthSession.class).isEmpty());
    }

    @Test
    public void nullTokensDoNotProduceNullStrings() {
        // Backend co the tra {"accessToken":null}; getter phai tra "" chu khong
        // phai null, neu khong UI se NPE khi kiem tra isEmpty().
        AuthSession session = parse("{\"accessToken\":null,\"refreshToken\":null}",
                AuthSession.class);

        assertEquals("", session.getAccessToken());
        assertEquals("", session.getRefreshToken());
        assertTrue(session.isEmpty());
    }

    @Test
    public void authSessionToStringHidesTokens() {
        AuthSession session = parse("{\"accessToken\":\"super-secret-access\","
                + "\"refreshToken\":\"super-secret-refresh\"}", AuthSession.class);

        String text = session.toString();
        assertFalse(text.contains("super-secret-access"));
        assertFalse(text.contains("super-secret-refresh"));
        assertTrue(text.contains("<hidden>"));
    }

    // -------------------------------------------------------------- TotpSetup

    @Test
    public void totpSetupReadsRegisterPayload() {
        TotpSetup setup = parse("{\"userId\":12,\"phoneNumber\":\"0901234567\","
                + "\"secret\":\"JBSWY3DPEHPK3PXP\","
                + "\"otpauthUri\":\"otpauth://totp/StudyY:0901234567?secret=JBSWY3DPEHPK3PXP\","
                + "\"issuer\":\"StudyY\",\"algorithm\":\"SHA1\",\"digits\":6,"
                + "\"periodSeconds\":30}", TotpSetup.class);

        assertEquals(12L, setup.getUserId());
        assertEquals("0901234567", setup.getPhoneNumber());
        assertEquals("JBSWY3DPEHPK3PXP", setup.getSecret());
        assertTrue(setup.getOtpauthUri().startsWith("otpauth://totp/"));
        assertEquals("StudyY", setup.getIssuer());
        assertEquals("SHA1", setup.getAlgorithm());
        assertEquals(6, setup.getDigits());
        assertEquals(30, setup.getPeriodSeconds());
    }

    @Test
    public void totpSetupUsesRfc6238DefaultsWhenFieldsMissing() {
        TotpSetup setup = parse("{\"secret\":\"ABC\"}", TotpSetup.class);
        assertEquals("StudyY", setup.getIssuer());
        assertEquals("SHA1", setup.getAlgorithm());
        assertEquals(6, setup.getDigits());
        assertEquals(30, setup.getPeriodSeconds());
    }

    @Test
    public void formattedSecretGroupsEveryFourCharacters() {
        TotpSetup setup = parse("{\"secret\":\"JBSWY3DPEHPK3PXP\"}", TotpSetup.class);
        assertEquals("JBSW Y3DP EHPK 3PXP", setup.getFormattedSecret());
    }

    // --------------------------------------------------------- RegisterResult

    @Test
    public void registerResultMarksAccountAsUnverified() {
        RegisterResult result = parse("{\"userId\":12,\"phoneNumber\":\"0901234567\","
                + "\"email\":\"an@example.com\",\"phoneVerified\":false,"
                + "\"verificationRequired\":true,"
                + "\"totp\":{\"secret\":\"ABC\",\"otpauthUri\":\"otpauth://x\"}}",
                RegisterResult.class);

        assertEquals(12L, result.getUserId());
        assertEquals("0901234567", result.getPhoneNumber());
        assertEquals("an@example.com", result.getEmail());
        assertFalse(result.isPhoneVerified());
        assertTrue(result.isVerificationRequired());
        assertNotNull(result.getTotp());
        assertEquals("ABC", result.getTotp().getSecret());
    }

    @Test
    public void registerResultToleratesMissingTotpBlock() {
        assertNull(parse("{\"userId\":1}", RegisterResult.class).getTotp());
    }

    // ------------------------------------------------------ TotpConfirmResult

    @Test
    public void totpConfirmReadsRecoveryCodes() {
        TotpConfirmResult result = parse("{\"totpEnabled\":true,\"phoneVerified\":true,"
                + "\"recoveryCodes\":[\"7QF4G-TU26X\",\"B2K9M-PQ4RT\"]}",
                TotpConfirmResult.class);

        assertTrue(result.isTotpEnabled());
        assertTrue(result.isPhoneVerified());
        assertTrue(result.hasRecoveryCodes());

        List<String> codes = result.getRecoveryCodes();
        assertEquals(2, codes.size());
        assertEquals("7QF4G-TU26X", codes.get(0));
    }

    @Test
    public void totpConfirmReturnsEmptyListWhenNoCodes() {
        TotpConfirmResult result = parse("{}", TotpConfirmResult.class);
        assertFalse(result.hasRecoveryCodes());
        assertTrue(result.getRecoveryCodes().isEmpty());
    }

    // ------------------------------------------------------ GoogleLoginResult

    @Test
    public void googleLoginForCompletedAccountExposesSession() {
        GoogleLoginResult result = parse("{\"onboardingRequired\":false,"
                + "\"nextStep\":\"DONE\",\"linkToken\":null,"
                + "\"linkTokenExpiresInSeconds\":0,"
                + "\"account\":{\"userId\":12,\"fullName\":\"Nguyễn Văn An\","
                + "\"email\":\"an@gmail.com\",\"phoneNumber\":\"0901234567\","
                + "\"avatarUrl\":\"https://lh3.googleusercontent.com/x\"},"
                + "\"session\":{\"accessToken\":\"a\",\"refreshToken\":\"b\","
                + "\"expiresInSeconds\":900}}", GoogleLoginResult.class);

        assertFalse(result.isOnboardingRequired());
        assertEquals(GoogleLoginResult.STEP_DONE, result.getNextStep());
        assertNull(result.getLinkToken());
        assertTrue(result.hasSession());
        assertEquals("a", result.getSession().getAccessToken());
        assertNotNull(result.getAccount());
        assertEquals("an@gmail.com", result.getAccount().getEmail());
        assertEquals("0901234567", result.getAccount().getPhoneNumber());
    }

    @Test
    public void googleLoginForNewAccountRequiresPhoneLink() {
        GoogleLoginResult result = parse("{\"onboardingRequired\":true,"
                + "\"nextStep\":\"PHONE\",\"linkToken\":\"link-abc\","
                + "\"linkTokenExpiresInSeconds\":900,"
                + "\"account\":{\"userId\":21,\"email\":\"a@gmail.com\"},"
                + "\"session\":null}", GoogleLoginResult.class);

        assertTrue(result.isOnboardingRequired());
        assertTrue(result.needsPhoneLink());
        assertFalse(result.needsTotpConfirm());
        assertEquals("link-abc", result.getLinkToken());
        assertEquals(900L, result.getLinkTokenExpiresInSeconds());
        assertNull(result.getSession());
        assertFalse(result.hasSession());
    }

    @Test
    public void googleLoginResumeStepNeedsTotpConfirm() {
        GoogleLoginResult result = parse("{\"onboardingRequired\":true,"
                + "\"nextStep\":\"TOTP\",\"linkToken\":\"link-abc\"}",
                GoogleLoginResult.class);

        assertTrue(result.needsTotpConfirm());
        assertFalse(result.needsPhoneLink());
    }

    // ------------------------------------------- Google phone link / register

    @Test
    public void phoneLinkResultCarriesNewQr() {
        GooglePhoneLinkResult result = parse("{\"userId\":21,"
                + "\"phoneNumber\":\"0901234567\","
                + "\"totp\":{\"secret\":\"NEWSECRET\",\"otpauthUri\":\"otpauth://y\"}}",
                GooglePhoneLinkResult.class);

        assertEquals(21L, result.getUserId());
        assertEquals("0901234567", result.getPhoneNumber());
        assertEquals("NEWSECRET", result.getTotp().getSecret());
    }

    @Test
    public void googleRegisterResultExposesSessionAndCodes() {
        GoogleRegisterResult result = parse("{\"session\":{\"accessToken\":\"a\","
                + "\"refreshToken\":\"b\"},\"totpEnabled\":true,"
                + "\"phoneVerified\":true,\"recoveryCodes\":[\"CODE1\"]}",
                GoogleRegisterResult.class);

        assertTrue(result.hasSession());
        assertEquals(1, result.getRecoveryCodes().size());
        assertEquals("CODE1", result.getRecoveryCodes().get(0));
        assertTrue(result.isTotpEnabled());
    }

    @Test
    public void googleRegisterWithoutSessionIsDetectable() {
        GoogleRegisterResult result = parse("{}", GoogleRegisterResult.class);
        assertFalse(result.hasSession());
        assertNull(result.getSession());
    }
}
