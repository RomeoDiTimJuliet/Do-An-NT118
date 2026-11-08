package com.doan.studyy.data.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;

import java.util.List;

/**
 * Kiem tra map JSON cua cac model con lai voi dung du lieu backend tra ve
 * (xem {@code docs/API.md} muc 3.1).
 */
public class AuthModelsTest {

    // ------------------------------------------------------------ AuthSession

    @Test
    public void authSessionReadsLoginResponse() throws Exception {
        AuthSession session = AuthSession.fromJson(new JSONObject()
                .put("accessToken", "eyJhbGciOiJIUzI1NiIs")
                .put("refreshToken", "9f1c2d")
                .put("tokenType", "Bearer")
                .put("expiresInSeconds", 900));

        assertEquals("eyJhbGciOiJIUzI1NiIs", session.getAccessToken());
        assertEquals("9f1c2d", session.getRefreshToken());
        assertEquals("Bearer", session.getTokenType());
        assertEquals(900L, session.getExpiresInSeconds());
        assertFalse(session.isEmpty());
    }

    @Test
    public void authSessionDefaultsToBearerAndFifteenMinutes() throws Exception {
        AuthSession session = AuthSession.fromJson(new JSONObject()
                .put("accessToken", "a")
                .put("refreshToken", "b"));

        assertEquals("Bearer", session.getTokenType());
        assertEquals(900L, session.getExpiresInSeconds());
    }

    @Test
    public void emptySessionIsDetectable() throws Exception {
        assertTrue(AuthSession.fromJson(new JSONObject()).isEmpty());
    }

    @Test
    public void authSessionToStringHidesTokens() throws Exception {
        AuthSession session = AuthSession.fromJson(new JSONObject()
                .put("accessToken", "super-secret-access")
                .put("refreshToken", "super-secret-refresh"));

        String text = session.toString();
        assertFalse(text.contains("super-secret-access"));
        assertFalse(text.contains("super-secret-refresh"));
        assertTrue(text.contains("<hidden>"));
    }

    // -------------------------------------------------------------- TotpSetup

    @Test
    public void totpSetupReadsRegisterPayload() throws Exception {
        JSONObject json = new JSONObject()
                .put("userId", 12)
                .put("phoneNumber", "0901234567")
                .put("secret", "JBSWY3DPEHPK3PXP")
                .put("otpauthUri", "otpauth://totp/StudyY:0901234567?secret=JBSWY3DPEHPK3PXP")
                .put("issuer", "StudyY")
                .put("algorithm", "SHA1")
                .put("digits", 6)
                .put("periodSeconds", 30);

        TotpSetup setup = TotpSetup.fromJson(json);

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
    public void totpSetupUsesRfc6238DefaultsWhenFieldsMissing() throws Exception {
        TotpSetup setup = TotpSetup.fromJson(new JSONObject().put("secret", "ABC"));
        assertEquals("StudyY", setup.getIssuer());
        assertEquals("SHA1", setup.getAlgorithm());
        assertEquals(6, setup.getDigits());
        assertEquals(30, setup.getPeriodSeconds());
    }

    @Test
    public void formattedSecretGroupsEveryFourCharacters() throws Exception {
        TotpSetup setup = TotpSetup.fromJson(new JSONObject().put("secret", "JBSWY3DPEHPK3PXP"));
        assertEquals("JBSW Y3DP EHPK 3PXP", setup.getFormattedSecret());
    }

    // --------------------------------------------------------- RegisterResult

    @Test
    public void registerResultMarksAccountAsUnverified() throws Exception {
        JSONObject json = new JSONObject()
                .put("userId", 12)
                .put("phoneNumber", "0901234567")
                .put("phoneVerified", false)
                .put("verificationRequired", true)
                .put("totp", new JSONObject().put("secret", "ABC").put("otpauthUri", "otpauth://x"));

        RegisterResult result = RegisterResult.fromJson(json);

        assertEquals(12L, result.getUserId());
        assertEquals("0901234567", result.getPhoneNumber());
        assertFalse(result.isPhoneVerified());
        assertTrue(result.isVerificationRequired());
        assertNotNull(result.getTotp());
        assertEquals("ABC", result.getTotp().getSecret());
    }

    @Test
    public void registerResultToleratesMissingTotpBlock() throws Exception {
        RegisterResult result = RegisterResult.fromJson(new JSONObject().put("userId", 1));
        assertNull(result.getTotp());
    }

    // ------------------------------------------------------ TotpConfirmResult

    @Test
    public void totpConfirmReadsRecoveryCodes() throws Exception {
        JSONObject json = new JSONObject()
                .put("totpEnabled", true)
                .put("phoneVerified", true)
                .put("recoveryCodes", new org.json.JSONArray()
                        .put("7QF4G-TU26X")
                        .put("B2K9M-PQ4RT"));

        TotpConfirmResult result = TotpConfirmResult.fromJson(json);

        assertTrue(result.isTotpEnabled());
        assertTrue(result.isPhoneVerified());
        assertTrue(result.hasRecoveryCodes());
        List<String> codes = result.getRecoveryCodes();
        assertEquals(2, codes.size());
        assertEquals("7QF4G-TU26X", codes.get(0));
    }

    @Test
    public void totpConfirmReturnsEmptyListWhenNoCodes() throws Exception {
        TotpConfirmResult result = TotpConfirmResult.fromJson(new JSONObject());
        assertFalse(result.hasRecoveryCodes());
        assertTrue(result.getRecoveryCodes().isEmpty());
    }

    // ------------------------------------------------------ GoogleLoginResult

    @Test
    public void googleLoginForCompletedAccountExposesSession() throws Exception {
        JSONObject json = new JSONObject()
                .put("onboardingRequired", false)
                .put("nextStep", "DONE")
                .put("linkToken", JSONObject.NULL)
                .put("linkTokenExpiresInSeconds", 0)
                .put("account", new JSONObject()
                        .put("userId", 12)
                        .put("fullName", "Nguyễn Văn An")
                        .put("email", "an@gmail.com")
                        .put("phoneNumber", "0901234567")
                        .put("avatarUrl", "https://lh3.googleusercontent.com/x"))
                .put("session", new JSONObject()
                        .put("accessToken", "a")
                        .put("refreshToken", "b")
                        .put("expiresInSeconds", 900));

        GoogleLoginResult result = GoogleLoginResult.fromJson(json);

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
    public void googleLoginForNewAccountRequiresPhoneLink() throws Exception {
        JSONObject json = new JSONObject()
                .put("onboardingRequired", true)
                .put("nextStep", "PHONE")
                .put("linkToken", "link-abc")
                .put("linkTokenExpiresInSeconds", 900)
                .put("account", new JSONObject().put("userId", 21).put("email", "a@gmail.com"))
                .put("session", JSONObject.NULL);

        GoogleLoginResult result = GoogleLoginResult.fromJson(json);

        assertTrue(result.isOnboardingRequired());
        assertTrue(result.needsPhoneLink());
        assertFalse(result.needsTotpConfirm());
        assertEquals("link-abc", result.getLinkToken());
        assertEquals(900L, result.getLinkTokenExpiresInSeconds());
        assertNull(result.getSession());
        assertFalse(result.hasSession());
    }

    @Test
    public void googleLoginResumeStepNeedsTotpConfirm() throws Exception {
        GoogleLoginResult result = GoogleLoginResult.fromJson(new JSONObject()
                .put("onboardingRequired", true)
                .put("nextStep", "TOTP")
                .put("linkToken", "link-abc"));

        assertTrue(result.needsTotpConfirm());
        assertFalse(result.needsPhoneLink());
    }

    // ------------------------------------------- Google phone link / register

    @Test
    public void phoneLinkResultCarriesNewQr() throws Exception {
        JSONObject json = new JSONObject()
                .put("userId", 21)
                .put("phoneNumber", "0901234567")
                .put("totp", new JSONObject().put("secret", "NEWSECRET").put("otpauthUri", "otpauth://y"));

        GooglePhoneLinkResult result = GooglePhoneLinkResult.fromJson(json);

        assertEquals(21L, result.getUserId());
        assertEquals("0901234567", result.getPhoneNumber());
        assertEquals("NEWSECRET", result.getTotp().getSecret());
    }

    @Test
    public void googleRegisterResultExposesSessionAndCodes() throws Exception {
        JSONObject json = new JSONObject()
                .put("session", new JSONObject().put("accessToken", "a").put("refreshToken", "b"))
                .put("totpEnabled", true)
                .put("phoneVerified", true)
                .put("recoveryCodes", new org.json.JSONArray().put("CODE1"));

        GoogleRegisterResult result = GoogleRegisterResult.fromJson(json);

        assertTrue(result.hasSession());
        assertEquals(1, result.getRecoveryCodes().size());
        assertEquals("CODE1", result.getRecoveryCodes().get(0));
        assertTrue(result.isTotpEnabled());
    }

    @Test
    public void googleRegisterWithoutSessionIsDetectable() throws Exception {
        GoogleRegisterResult result = GoogleRegisterResult.fromJson(new JSONObject());
        assertFalse(result.hasSession());
        assertNull(result.getSession());
    }
}
