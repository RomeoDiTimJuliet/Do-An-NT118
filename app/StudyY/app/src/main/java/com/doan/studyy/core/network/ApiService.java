package com.doan.studyy.core.network;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.body.BulkQuestionsBody;
import com.doan.studyy.core.network.body.ChangePasswordBody;
import com.doan.studyy.core.network.body.ChangePhoneBody;
import com.doan.studyy.core.network.body.CreateTestBody;
import com.doan.studyy.core.network.body.DeleteAccountBody;
import com.doan.studyy.core.network.body.LinkGoogleBody;
import com.doan.studyy.core.network.body.ForgotPasswordBody;
import com.doan.studyy.core.network.body.GoogleLoginBody;
import com.doan.studyy.core.network.body.GooglePhoneConfirmBody;
import com.doan.studyy.core.network.body.GooglePhoneLinkBody;
import com.doan.studyy.core.network.body.LoginBody;
import com.doan.studyy.core.network.body.PasskeyFinishBody;
import com.doan.studyy.data.model.PasskeyInfo;
import com.doan.studyy.data.model.PasskeyOptions;
import com.doan.studyy.core.network.body.RefreshTokenBody;
import com.doan.studyy.core.network.body.RegisterBody;
import com.doan.studyy.core.network.body.ResetPasswordBody;
import com.doan.studyy.core.network.body.SaveAnswerBody;
import com.doan.studyy.core.network.body.StartStudySessionBody;
import com.doan.studyy.core.network.body.DeviceSyncBody;
import com.doan.studyy.core.network.body.FlashcardFolderBody;
import com.doan.studyy.core.network.body.FlashcardInputBody;
import com.doan.studyy.core.network.body.FlashcardResultBody;
import com.doan.studyy.core.network.body.FlashcardSetBody;
import com.doan.studyy.core.network.body.FlashcardSetUpdateBody;
import com.doan.studyy.data.model.FlashcardFolderRemote;
import com.doan.studyy.data.model.FlashcardPage;
import com.doan.studyy.data.model.FlashcardRemote;
import com.doan.studyy.data.model.FlashcardResultRemote;
import com.doan.studyy.data.model.FlashcardSetRemote;
import com.doan.studyy.data.model.FlashcardStats;
import okhttp3.MediaType;
import okhttp3.RequestBody;
import com.doan.studyy.core.network.body.ScheduleEventBody;
import com.doan.studyy.core.network.body.StudyGoalBody;
import com.doan.studyy.data.model.DeviceSyncResult;
import com.doan.studyy.data.model.ScheduleEventRemote;
import com.doan.studyy.core.network.body.UpdateStudyGoalBody;
import com.doan.studyy.data.model.StudyGoal;
import com.doan.studyy.data.model.StudyGoalWeekDay;
import com.doan.studyy.core.network.body.TotpConfirmBody;
import com.doan.studyy.core.network.body.TotpSetupBody;
import com.doan.studyy.core.network.body.UpdateProfileBody;
import com.doan.studyy.core.network.body.UpdateTestBody;
import com.doan.studyy.data.model.AuthSession;
import com.doan.studyy.data.model.GoogleLoginResult;
import com.doan.studyy.data.model.GooglePhoneLinkResult;
import com.doan.studyy.data.model.GoogleRegisterResult;
import com.doan.studyy.data.model.OwnerQuestionRemote;
import com.doan.studyy.data.model.RegisterResult;
import com.doan.studyy.data.model.StudyActivityType;
import com.doan.studyy.data.model.StudySession;
import com.doan.studyy.data.model.StudyStatistics;
import com.doan.studyy.data.model.TestAttemptMineRemote;
import com.doan.studyy.data.model.TestAttemptRemote;
import com.doan.studyy.data.model.TestDetailRemote;
import com.doan.studyy.data.model.TestPage;
import com.doan.studyy.data.model.TestReviewRemote;
import com.doan.studyy.data.model.TestSummaryRemote;
import com.doan.studyy.data.model.TotpConfirmResult;
import com.doan.studyy.data.model.TotpSetup;
import com.doan.studyy.data.model.User;
import com.google.gson.JsonElement;

import java.util.List;
import java.util.Map;

/**
 * Facade của tầng network: mỗi phương thức tạo một {@link ApiCall} đã cấu hình
 * sẵn nhưng chưa gửi.
 *
 * <p>Vì sao cần lớp này thay vì gọi thẳng {@link StudyYApi}: {@link ApiCall}
 * cần biết endpoint nào cần token và endpoint nào <strong>phải</strong> có {@code data},
 * để phân biệt "server không trả dữ liệu" (lỗi) với "endpoint không có dữ liệu
 * trả về" (bình thường, ví dụ {@code /study-sessions/active} trả 204).
 *
 * <p>ViewModel chỉ làm việc với lớp này, không gọi {@link StudyYApi} trực tiếp,
 * để quy tắc "đăng nhập thì lưu token, đăng xuất thì xóa token" nằm ở một chỗ.
 */
public final class ApiService {

    private final StudyYApi api;

    ApiService(@NonNull ApiClient client, @NonNull StudyYApi api) {
        this.api = api;
    }

    // ================================================================ đăng ký

    /** {@code POST /auth/register} — trả về secret TOTP để vẽ QR. */
    @NonNull
    public ApiCall<RegisterResult> register(@NonNull RegisterBody body) {
        return call(
                "POST auth/register",
                false,
                true,
                () -> api.register(body)
        );
    }

    /** {@code POST /auth/totp/setup} — cấp lại secret khi chưa kích hoạt. */
    @NonNull
    public ApiCall<TotpSetup> setupTotp(@NonNull String phoneNumber, @NonNull String password) {
        TotpSetupBody body = new TotpSetupBody(phoneNumber, password);
        return call(
                "POST auth/totp/setup",
                false,
                true,
                () -> api.setupTotp(body)
        );
    }

    /** {@code POST /auth/totp/confirm} — kích hoạt tài khoản, nhận mã khôi phục. */
    @NonNull
    public ApiCall<TotpConfirmResult> confirmTotp(@NonNull String phoneNumber, @NonNull String code) {
        TotpConfirmBody body = new TotpConfirmBody(phoneNumber, code);
        return call(
                "POST auth/totp/confirm",
                false,
                true,
                () -> api.confirmTotp(body)
        );
    }

    // ============================================================== đăng nhập

    /**
     * {@code POST /auth/login} bằng số điện thoại.
     *
     * <p>Nếu người dùng nhập email, tạo body bằng {@link LoginBody#byEmail(String, String)}
     * rồi gọi {@link #login(LoginBody)}.
     */
    @NonNull
    public ApiCall<AuthSession> login(@NonNull String phoneNumber, @NonNull String password) {
        return login(LoginBody.byPhone(phoneNumber, password));
    }

    /** {@code POST /auth/login} với body bất kỳ (email hoặc số). */
    @NonNull
    public ApiCall<AuthSession> login(@NonNull LoginBody body) {
        return call(
                "POST auth/login",
                false,
                true,
                () -> api.login(body)
        );
    }

    /** {@code POST /auth/refresh} — đổi refresh token lấy cặp mới. */
    @NonNull
    public ApiCall<AuthSession> refresh(@NonNull String refreshToken) {
        RefreshTokenBody body = new RefreshTokenBody(refreshToken);
        return call(
                "POST auth/refresh",
                false,
                true,
                () -> api.refresh(body)
        );
    }

    /**
     * {@code POST /auth/logout} — thu hồi refresh token.
     *
     * <p>Không cần Bearer: endpoint xác định phiên bằng chính refresh token
     * trong body, nên đăng xuất vẫn chạy khi access token đã hết hạn.
     */
    @NonNull
    public ApiCall<Void> logout(@NonNull String refreshToken) {
        RefreshTokenBody body = new RefreshTokenBody(refreshToken);
        return call(
                "POST auth/logout",
                false,
                false,
                () -> api.logout(body)
        );
    }

    /** {@code GET /auth/me} — hồ sơ người dùng đang đăng nhập. */
    @NonNull
    public ApiCall<User> me() {
        return call(
                "GET auth/me",
                true,
                true,
                api::me
        );
    }

    // ================================================================ mật khẩu

    /** {@code POST /auth/password/forgot} — luôn 200, không lộ tài khoản. */
    @NonNull
    public ApiCall<Void> forgotPassword(@NonNull String phoneNumber) {
        ForgotPasswordBody body = new ForgotPasswordBody(phoneNumber);
        return call(
                "POST auth/password/forgot",
                false,
                false,
                () -> api.forgotPassword(body)
        );
    }

    /** {@code POST /auth/password/reset} — đặt lại bằng mã TOTP / mã khôi phục. */
    @NonNull
    public ApiCall<Void> resetPassword(
            @NonNull String phoneNumber,
            @NonNull String code,
            @NonNull String newPassword,
            @NonNull String confirmPassword
    ) {
        ResetPasswordBody body = new ResetPasswordBody(
                phoneNumber, code, newPassword, confirmPassword);
        return call(
                "POST auth/password/reset",
                false,
                false,
                () -> api.resetPassword(body)
        );
    }

    /** {@code POST /auth/password/change} — đổi (hoặc đặt lần đầu) mật khẩu. */
    @NonNull
    public ApiCall<Void> changePassword(
            @NonNull String newPassword,
            @NonNull String confirmPassword,
            @Nullable String currentPassword,
            @Nullable String totpCode
    ) {
        ChangePasswordBody body = new ChangePasswordBody(
                newPassword, confirmPassword, currentPassword, totpCode);
        return call(
                "POST auth/password/change",
                true,
                false,
                () -> api.changePassword(body)
        );
    }

    // ================================================================== google

    /** {@code POST /auth/oauth/google} — đổi Google ID token thành phiên StudyY. */
    @NonNull
    public ApiCall<GoogleLoginResult> loginWithGoogle(@NonNull String idToken) {
        GoogleLoginBody body = new GoogleLoginBody(idToken);
        return call(
                "POST auth/oauth/google",
                false,
                true,
                () -> api.loginWithGoogle(body)
        );
    }

    /** {@code POST /auth/oauth/google/phone} — gắn số điện thoại, nhận QR. */
    @NonNull
    public ApiCall<GooglePhoneLinkResult> linkGooglePhone(
            @NonNull String linkToken,
            @NonNull String phoneNumber,
            @Nullable String lastName,
            @Nullable String firstName
    ) {
        GooglePhoneLinkBody body =
                GooglePhoneLinkBody.link(linkToken, phoneNumber, lastName, firstName);
        return call(
                "POST auth/oauth/google/phone",
                false,
                true,
                () -> api.linkGooglePhone(body)
        );
    }

    /** {@code POST /auth/oauth/google/phone/resume} — lấy lại QR. */
    @NonNull
    public ApiCall<GooglePhoneLinkResult> resumeGooglePhoneLink(@NonNull String linkToken) {
        GooglePhoneLinkBody body = GooglePhoneLinkBody.resume(linkToken);
        return call(
                "POST auth/oauth/google/phone/resume",
                false,
                true,
                () -> api.resumeGooglePhoneLink(body)
        );
    }

    /** {@code POST /auth/oauth/google/phone/confirm} — xác nhận mã, nhận phiên. */
    @NonNull
    public ApiCall<GoogleRegisterResult> confirmGooglePhoneLink(
            @NonNull String linkToken,
            @NonNull String code
    ) {
        GooglePhoneConfirmBody body = new GooglePhoneConfirmBody(linkToken, code);
        return call(
                "POST auth/oauth/google/phone/confirm",
                false,
                true,
                () -> api.confirmGooglePhoneLink(body)
        );
    }

    // ================================================================== passkey

    /** {@code POST /auth/passkeys/login/options} - xin challenge đăng nhập. */
    @NonNull
    public ApiCall<PasskeyOptions> passkeyLoginOptions() {
        return call(
                "POST auth/passkeys/login/options",
                false,
                true,
                api::passkeyLoginOptions
        );
    }

    /** {@code POST /auth/passkeys/login/finish} - gửi kết quả, nhận phiên. */
    @NonNull
    public ApiCall<AuthSession> passkeyLoginFinish(
            @NonNull String requestId,
            @NonNull String credentialJson
    ) {
        PasskeyFinishBody body = new PasskeyFinishBody(requestId, credentialJson, null);
        return call(
                "POST auth/passkeys/login/finish",
                false,
                true,
                () -> api.passkeyLoginFinish(body)
        );
    }

    /** {@code POST /auth/passkeys/register/options} - cần đăng nhập. */
    @NonNull
    public ApiCall<PasskeyOptions> passkeyRegisterOptions() {
        return call(
                "POST auth/passkeys/register/options",
                true,
                true,
                api::passkeyRegisterOptions
        );
    }

    /** {@code POST /auth/passkeys/register/finish} - cần đăng nhập. */
    @NonNull
    public ApiCall<PasskeyInfo> passkeyRegisterFinish(
            @NonNull String requestId,
            @NonNull String credentialJson,
            @Nullable String name
    ) {
        PasskeyFinishBody body = new PasskeyFinishBody(requestId, credentialJson, name);
        return call(
                "POST auth/passkeys/register/finish",
                true,
                true,
                () -> api.passkeyRegisterFinish(body)
        );
    }

    // =============================================================== tài khoản

    /**
     * {@code PUT /users/me} — sửa họ và tên.
     *
     * <p>Chỉ họ và tên: số điện thoại/email là định danh đăng nhập nên phải xác
     * minh lại (chưa có luồng đó), còn mật khẩu có {@code /auth/password/change}.
     */
    @NonNull
    public ApiCall<User> updateProfile(@NonNull String lastName, @NonNull String firstName) {
        UpdateProfileBody body = new UpdateProfileBody(lastName, firstName);
        return call(
                "PUT users/me",
                true,
                true,
                () -> api.updateProfile(body)
        );
    }

    /** {@code PUT /users/me/phone} — đổi số điện thoại, cần mã TOTP hiện tại. */
    @NonNull
    public ApiCall<User> changePhone(@NonNull String newPhone, @NonNull String code) {
        ChangePhoneBody body = new ChangePhoneBody(newPhone, code);
        return call(
                "PUT users/me/phone",
                true,
                true,
                () -> api.changePhone(body)
        );
    }

    /** {@code POST /users/me/google} — liên kết Google, chỉ làm được một lần. */
    @NonNull
    public ApiCall<User> linkGoogle(@NonNull String idToken) {
        LinkGoogleBody body = new LinkGoogleBody(idToken);
        return call(
                "POST users/me/google",
                true,
                true,
                () -> api.linkGoogle(body)
        );
    }

    /** {@code DELETE /users/me} — xóa vĩnh viễn tài khoản. */
    @NonNull
    public ApiCall<Void> deleteAccount(@Nullable String password) {
        DeleteAccountBody body = new DeleteAccountBody(password);
        return call(
                "DELETE users/me",
                true,
                false,
                () -> api.deleteAccount(body)
        );
    }

    /** {@code GET /health} — kiểm tra API còn sống. */
    @NonNull
    public ApiCall<Map<String, Object>> health() {
        return call(
                "GET health",
                false,
                true,
                api::health
        );
    }

    // ================================================================== study
    //
    // Tất cả đi qua proxy của auth service, cùng Bearer token với auth.
    // Study service tự xác thực token bằng cách gọi ngược lại /auth/me.

    /**
     * {@code POST /study-sessions/start} — bắt đầu phiên.
     *
     * <p>Idempotent: đã có phiên đang hoạt động thì server trả lại chính phiên
     * đó, không tạo phiên mới. Double-tap an toàn.
     */
    @NonNull
    public ApiCall<StudySession> startStudySession(@NonNull StudyActivityType type) {
        StartStudySessionBody body = new StartStudySessionBody(type);
        return call(
                "POST study-sessions/start",
                true,
                true,
                () -> api.startStudySession(body)
        );
    }

    /** {@code POST /study-sessions/{id}/end} — kết thúc phiên, chốt số giây. */
    @NonNull
    public ApiCall<StudySession> endStudySession(long sessionId) {
        return call(
                "POST study-sessions/" + sessionId + "/end",
                true,
                true,
                () -> api.endStudySession(sessionId)
        );
    }

    /**
     * {@code POST /study-sessions/{id}/heartbeat} — báo "tôi vẫn đang học".
     *
     * <p>Gọi mỗi 45 giây khi app còn mở. Không có heartbeat thì server không
     * phân biệt được app bị kill với người dùng đang học và sẽ chốt thời gian
     * sai (hoặc phóng to lên hàng giờ).
     */
    @NonNull
    public ApiCall<StudySession> heartbeat(long sessionId) {
        return call(
                "POST study-sessions/" + sessionId + "/heartbeat",
                true,
                true,
                () -> api.heartbeat(sessionId)
        );
    }

    /**
     * {@code POST /study-sessions/active/heartbeat} — heartbeat cho phiên đang
     * hoạt động khi app không nhớ id.
     *
     * <p>Trả {@code null} khi không có phiên (204) — đó là trạng thái bình
     * thường, không phải lỗi.
     */
    @NonNull
    public ApiCall<StudySession> heartbeatActive() {
        return call(
                "POST study-sessions/active/heartbeat",
                true,
                false,
                api::heartbeatActive
        );
    }

    /**
     * {@code GET /study-sessions/active} — phiên đang hoạt động, {@code null}
     * khi không có (204).
     *
     * <p>Nếu phiên đã treo quá hạn heartbeat, server tự động đóng phiên và trả
     * về {@code COMPLETED} với {@code closedReason = STALE} — vẫn là dữ liệu,
     * không phải null.
     */
    @NonNull
    public ApiCall<StudySession> activeStudySession() {
        return call(
                "GET study-sessions/active",
                true,
                false,
                api::activeStudySession
        );
    }

    /**
     * {@code POST /study-sessions/{id}/face-down} — úp điện thoại xuống, bắt
     * đầu tính giờ.
     *
     * <p>{@code WAITING}/{@code PAUSED} chuyển sang {@code STUDYING} và mở
     * segment mới. Đang {@code STUDYING} thì trả lại trạng thái (idempotent).
     */
    @NonNull
    public ApiCall<StudySession> faceDown(long sessionId) {
        return call(
                "POST study-sessions/" + sessionId + "/face-down",
                true,
                true,
                () -> api.faceDown(sessionId)
        );
    }

    /**
     * {@code POST /study-sessions/{id}/pick-up} — nhấc điện thoại lên, tạm dừng.
     *
     * <p>{@code STUDYING} đóng segment và cộng dồn thời gian. Đang
     * {@code PAUSED} trả lại trạng thái (idempotent).
     */
    @NonNull
    public ApiCall<StudySession> pickUp(long sessionId) {
        return call(
                "POST study-sessions/" + sessionId + "/pick-up",
                true,
                true,
                () -> api.pickUp(sessionId)
        );
    }

    /**
     * {@code GET /study-sessions/active/outside-study} - phiên
     * {@code OUTSIDE_STUDY} đang hoạt động, {@code null} khi không có (204).
     */
    @NonNull
    public ApiCall<StudySession> activeOutsideStudy() {
        return call(
                "GET study-sessions/active/outside-study",
                true,
                false,
                api::activeOutsideStudy
        );
    }

    /**
     * {@code GET /study-sessions/statistics} - thời gian học thật.
     *
     * <p>Số liệu do server tính từ segment, cắt theo múi giờ của người dùng,
     * nên màn Trang chủ và màn Tổng thời gian học dùng chung một nguồn và
     * không bao giờ lệch nhau.
     */
    @NonNull
    public ApiCall<StudyStatistics> studyStatistics() {
        return studyStatistics(
                java.time.YearMonth.now().toString(),
                java.time.ZoneId.systemDefault().getId());
    }

    /**
     * Như {@link #studyStatistics()} nhưng cho tháng {@code month}
     * ({@code yyyy-MM}) và múi giờ {@code timeZone} do người dùng chọn.
     */
    @NonNull
    public ApiCall<StudyStatistics> studyStatistics(
            @NonNull String month,
            @NonNull String timeZone
    ) {
        return call(
                "GET study-sessions/statistics",
                true,
                true,
                () -> api.studyStatistics(month, timeZone)
        );
    }

    /** Như trên, kèm {@code date} (yyyy-MM-dd) để lấy số liệu ngày và tuần của ngày đó. */
    @NonNull
    public ApiCall<StudyStatistics> studyStatistics(
            @NonNull String month,
            @NonNull String timeZone,
            @NonNull String date
    ) {
        return call(
                "GET study-sessions/statistics?date",
                true,
                true,
                () -> api.studyStatisticsOfDay(month, timeZone, date)
        );
    }

    // ============================================================== mục tiêu

    /** {@code GET /study-goals} - mục tiêu hiệu lực của {@code date} (yyyy-MM-dd). */
    @NonNull
    public ApiCall<List<StudyGoal>> studyGoals(@NonNull String date, @NonNull String timeZone) {
        return call(
                "GET study-goals",
                true,
                true,
                () -> api.studyGoals(date, timeZone)
        );
    }

    /** {@code GET /study-goals/week} - 7 ngày bắt đầu từ {@code start}. */
    @NonNull
    public ApiCall<List<StudyGoalWeekDay>> studyGoalWeek(
            @NonNull String start,
            @NonNull String timeZone
    ) {
        return call(
                "GET study-goals/week",
                true,
                true,
                () -> api.studyGoalWeek(start, timeZone)
        );
    }

    /** {@code POST /study-goals} - tạo mục tiêu. */
    @NonNull
    public ApiCall<StudyGoal> createStudyGoal(
            @NonNull StudyGoalBody body,
            @NonNull String timeZone
    ) {
        return call(
                "POST study-goals",
                true,
                true,
                () -> api.createStudyGoal(timeZone, body)
        );
    }

    /** {@code PUT /study-goals/{id}} - sửa chỉ số. */
    @NonNull
    public ApiCall<StudyGoal> updateStudyGoal(
            long id,
            @NonNull UpdateStudyGoalBody body,
            @NonNull String timeZone
    ) {
        return call(
                "PUT study-goals/" + id,
                true,
                true,
                () -> api.updateStudyGoal(id, timeZone, body)
        );
    }

    /** {@code DELETE /study-goals/{id}} - xóa; server trả 204 không body. */
    @NonNull
    public ApiCall<Void> deleteStudyGoal(long id) {
        return call(
                "DELETE study-goals/" + id,
                true,
                false,
                () -> api.deleteStudyGoal(id)
        );
    }

    // ================================================================== lịch

    /** {@code GET /schedule-events} - {@code from}/{@code to} là ISO-8601 UTC, tối đa 92 ngày. */
    @NonNull
    public ApiCall<List<ScheduleEventRemote>> scheduleEvents(
            @NonNull String from,
            @NonNull String to
    ) {
        return call(
                "GET schedule-events",
                true,
                true,
                () -> api.scheduleEvents(from, to)
        );
    }

    /** {@code PUT /schedule-events/{id}} - idempotent, gọi lại an toàn khi mạng chập chờn. */
    @NonNull
    public ApiCall<ScheduleEventRemote> upsertScheduleEvent(
            @NonNull String id,
            @NonNull ScheduleEventBody body
    ) {
        return call(
                "PUT schedule-events/" + id,
                true,
                true,
                () -> api.upsertScheduleEvent(id, body)
        );
    }

    /** {@code DELETE /schedule-events/{id}} - server trả 204 không body. */
    @NonNull
    public ApiCall<Void> deleteScheduleEvent(@NonNull String id) {
        return call(
                "DELETE schedule-events/" + id,
                true,
                false,
                () -> api.deleteScheduleEvent(id)
        );
    }

    /** {@code POST /schedule-events/sync} - tối đa 500 sự kiện mỗi lần. */
    @NonNull
    public ApiCall<DeviceSyncResult> syncScheduleEvents(@NonNull DeviceSyncBody body) {
        return call(
                "POST schedule-events/sync",
                true,
                true,
                () -> api.syncScheduleEvents(body)
        );
    }

    // ============================================================== flashcard

    /** {@code GET /flashcards/sets} - {@code scope}: all|mine; {@code sort}: name_asc|name_desc|newest|oldest. */
    @NonNull
    public ApiCall<FlashcardPage> flashcardSets(
            @Nullable String query,
            @Nullable String scope,
            @Nullable String sort,
            int page,
            int size
    ) {
        return call(
                "GET flashcards/sets",
                true,
                true,
                () -> api.flashcardSets(query, scope, sort, page, size)
        );
    }

    @NonNull
    public ApiCall<FlashcardSetRemote> createFlashcardSet(@NonNull FlashcardSetBody body) {
        return call(
                "POST flashcards/sets",
                true,
                true,
                () -> api.createFlashcardSet(body)
        );
    }

    /** {@code POST /flashcards/sets/import} - {@code content} là byte thô của tệp (tối đa 5 MB). */
    @NonNull
    public ApiCall<FlashcardSetRemote> importFlashcardSet(
            @NonNull String filename,
            @Nullable String name,
            @NonNull byte[] content
    ) {
        return call(
                "POST flashcards/sets/import",
                true,
                true,
                () -> api.importFlashcardSet(
                        filename,
                        name,
                        RequestBody.create(content, MediaType.parse("application/octet-stream")))
        );
    }

    @NonNull
    public ApiCall<FlashcardSetRemote> flashcardSet(long id) {
        return call(
                "GET flashcards/sets/" + id,
                true,
                true,
                () -> api.flashcardSet(id)
        );
    }

    @NonNull
    public ApiCall<FlashcardSetRemote> updateFlashcardSet(
            long id,
            @NonNull FlashcardSetUpdateBody body
    ) {
        return call(
                "PUT flashcards/sets/" + id,
                true,
                true,
                () -> api.updateFlashcardSet(id, body)
        );
    }

    @NonNull
    public ApiCall<Void> deleteFlashcardSet(long id) {
        return call(
                "DELETE flashcards/sets/" + id,
                true,
                false,
                () -> api.deleteFlashcardSet(id)
        );
    }

    @NonNull
    public ApiCall<FlashcardRemote> addFlashcard(long setId, @NonNull FlashcardInputBody body) {
        return call(
                "POST flashcards/sets/" + setId + "/cards",
                true,
                true,
                () -> api.addFlashcard(setId, body)
        );
    }

    @NonNull
    public ApiCall<FlashcardRemote> updateFlashcard(long id, @NonNull FlashcardInputBody body) {
        return call(
                "PUT flashcards/cards/" + id,
                true,
                true,
                () -> api.updateFlashcard(id, body)
        );
    }

    @NonNull
    public ApiCall<Void> deleteFlashcard(long id) {
        return call(
                "DELETE flashcards/cards/" + id,
                true,
                false,
                () -> api.deleteFlashcard(id)
        );
    }

    @NonNull
    public ApiCall<FlashcardResultRemote> recordFlashcardResult(
            long setId,
            @NonNull FlashcardResultBody body
    ) {
        return call(
                "POST flashcards/sets/" + setId + "/results",
                true,
                true,
                () -> api.recordFlashcardResult(setId, body)
        );
    }

    @NonNull
    public ApiCall<FlashcardStats> flashcardStats(long setId) {
        return call(
                "GET flashcards/sets/" + setId + "/stats",
                true,
                true,
                () -> api.flashcardStats(setId)
        );
    }

    @NonNull
    public ApiCall<List<FlashcardFolderRemote>> flashcardFolders() {
        return call(
                "GET flashcards/folders",
                true,
                true,
                api::flashcardFolders
        );
    }

    @NonNull
    public ApiCall<FlashcardFolderRemote> createFlashcardFolder(@NonNull FlashcardFolderBody body) {
        return call(
                "POST flashcards/folders",
                true,
                true,
                () -> api.createFlashcardFolder(body)
        );
    }

    @NonNull
    public ApiCall<FlashcardFolderRemote> renameFlashcardFolder(
            long id,
            @NonNull FlashcardFolderBody body
    ) {
        return call(
                "PUT flashcards/folders/" + id,
                true,
                true,
                () -> api.renameFlashcardFolder(id, body)
        );
    }

    @NonNull
    public ApiCall<Void> deleteFlashcardFolder(long id) {
        return call(
                "DELETE flashcards/folders/" + id,
                true,
                false,
                () -> api.deleteFlashcardFolder(id)
        );
    }

    // =================================================================== test

    /** {@code GET /public/tests} — danh sách đề thi công khai, không cần Bearer. */
    @NonNull
    public ApiCall<TestPage<TestSummaryRemote>> publicTests(
            @Nullable String query,
            int page,
            int size
    ) {
        return call(
                "GET public/tests",
                false,
                true,
                () -> api.publicTests(query, page, size)
        );
    }

    /** {@code GET /public/tests/{id}} — chi tiết đề thi công khai kèm câu hỏi. */
    @NonNull
    public ApiCall<TestDetailRemote> publicTest(long id) {
        return call(
                "GET public/tests/" + id,
                false,
                true,
                () -> api.publicTest(id)
        );
    }

    /** {@code GET /public/tests/code/{code}} — tìm đề thi công khai theo mã. */
    @NonNull
    public ApiCall<TestDetailRemote> publicTestByCode(@NonNull String code) {
        return call(
                "GET public/tests/code/" + code,
                false,
                true,
                () -> api.publicTestByCode(code)
        );
    }

    /** {@code GET /tests/mine} — danh sách đề thi của tôi (status có thể null). */
    @NonNull
    public ApiCall<TestPage<TestSummaryRemote>> myTests(
            @Nullable String status,
            int page,
            int size
    ) {
        return call(
                "GET tests/mine",
                true,
                true,
                () -> api.myTests(status, page, size)
        );
    }

    /** {@code POST /tests} — tạo đề thi mới ở trạng thái DRAFT. */
    @NonNull
    public ApiCall<TestSummaryRemote> createTest(@NonNull CreateTestBody body) {
        return call(
                "POST tests",
                true,
                true,
                () -> api.createTest(body)
        );
    }

    /** {@code GET /tests/{id}} — thông tin đề thi của chủ sở hữu. */
    @NonNull
    public ApiCall<TestSummaryRemote> ownedTest(long id) {
        return call(
                "GET tests/" + id,
                true,
                true,
                () -> api.ownedTest(id)
        );
    }

    /** {@code PATCH /tests/{id}} — cập nhật thông tin đề thi DRAFT. */
    @NonNull
    public ApiCall<TestSummaryRemote> updateTest(long id, @NonNull UpdateTestBody body) {
        return call(
                "PATCH tests/" + id,
                true,
                true,
                () -> api.updateTest(id, body)
        );
    }

    /** {@code DELETE /tests/{id}} — xóa đề thi, server trả 204. */
    @NonNull
    public ApiCall<Void> deleteTest(long id) {
        return call(
                "DELETE tests/" + id,
                true,
                false,
                () -> api.deleteTest(id)
        );
    }

    /** {@code GET /tests/{id}/questions} — danh sách câu hỏi của chủ sở hữu. */
    @NonNull
    public ApiCall<List<OwnerQuestionRemote>> ownedTestQuestions(long id) {
        return call(
                "GET tests/" + id + "/questions",
                true,
                true,
                () -> api.ownedTestQuestions(id)
        );
    }

    /** {@code POST /tests/{id}/questions/bulk} — thêm hàng loạt câu hỏi vào đề DRAFT. */
    @NonNull
    public ApiCall<List<OwnerQuestionRemote>> addQuestionsBulk(
            long testId,
            @NonNull BulkQuestionsBody body
    ) {
        return call(
                "POST tests/" + testId + "/questions/bulk",
                true,
                true,
                () -> api.addQuestionsBulk(testId, body)
        );
    }

    /** {@code PATCH /tests/{id}/questions/{qid}} — sửa nội dung câu hỏi. */
    @NonNull
    public ApiCall<JsonElement> updateQuestion(
            long testId,
            long questionId,
            @NonNull com.doan.studyy.core.network.body.UpdateQuestionBody body
    ) {
        return call(
                "PATCH tests/" + testId + "/questions/" + questionId,
                true,
                true,
                () -> api.updateQuestion(testId, questionId, body)
        );
    }

    /** {@code DELETE /tests/{id}/questions/{qid}} — xóa câu hỏi (đề DRAFT). */
    @NonNull
    public ApiCall<Void> deleteQuestion(long testId, long questionId) {
        return call(
                "DELETE tests/" + testId + "/questions/" + questionId,
                true,
                false,
                () -> api.deleteQuestion(testId, questionId)
        );
    }

    /** {@code PATCH /tests/{id}/questions/{qid}/options/{oid}} — sửa đáp án. */
    @NonNull
    public ApiCall<JsonElement> updateOption(
            long testId,
            long questionId,
            long optionId,
            @NonNull com.doan.studyy.core.network.body.UpdateOptionBody body
    ) {
        return call(
                "PATCH tests/" + testId + "/questions/" + questionId + "/options/" + optionId,
                true,
                true,
                () -> api.updateOption(testId, questionId, optionId, body)
        );
    }

    /** {@code POST /tests/{id}/publish} — xuất bản đề thi DRAFT. */
    @NonNull
    public ApiCall<TestSummaryRemote> publishTest(long testId) {
        return call(
                "POST tests/" + testId + "/publish",
                true,
                true,
                () -> api.publishTest(testId)
        );
    }

    /** {@code POST /tests/{id}/attempts} — bắt đầu hoặc tiếp tục lượt làm bài. */
    @NonNull
    public ApiCall<TestAttemptRemote> startTestAttempt(long testId) {
        return call(
                "POST tests/" + testId + "/attempts",
                true,
                true,
                () -> api.startTestAttempt(testId)
        );
    }

    /** {@code PUT /attempts/{id}/answer} — lưu đáp án cho một câu hỏi. */
    @NonNull
    public ApiCall<JsonElement> saveTestAnswer(
            long attemptId,
            long questionId,
            long optionId
    ) {
        SaveAnswerBody body = new SaveAnswerBody(questionId, optionId);
        return call(
                "PUT attempts/" + attemptId + "/answer",
                true,
                true,
                () -> api.saveTestAnswer(attemptId, body)
        );
    }

    /** {@code DELETE /attempts/{id}/answer?questionId=} — bỏ chọn đáp án. */
    @NonNull
    public ApiCall<JsonElement> clearTestAnswer(long attemptId, long questionId) {
        return call(
                "DELETE attempts/" + attemptId + "/answer",
                true,
                true,
                () -> api.clearTestAnswer(attemptId, questionId)
        );
    }

    /** {@code POST /attempts/{id}/submit} — nộp bài và chấm điểm. */
    @NonNull
    public ApiCall<TestAttemptRemote> submitTestAttempt(long attemptId) {
        return call(
                "POST attempts/" + attemptId + "/submit",
                true,
                true,
                () -> api.submitTestAttempt(attemptId)
        );
    }

    /** {@code GET /attempts/{id}/result} — kết quả lượt làm bài đã nộp. */
    @NonNull
    public ApiCall<TestAttemptRemote> testAttemptResult(long attemptId) {
        return call(
                "GET attempts/" + attemptId + "/result",
                true,
                true,
                () -> api.testAttemptResult(attemptId)
        );
    }

    /** {@code GET /attempts/mine} — danh sách lượt làm bài đã hoàn thành. */
    @NonNull
    public ApiCall<TestPage<TestAttemptMineRemote>> myTestAttempts(int page, int size) {
        return call(
                "GET attempts/mine",
                true,
                true,
                () -> api.myTestAttempts(page, size)
        );
    }

    /** {@code GET /attempts/{id}/review} — xem lại đáp án lượt làm bài. */
    @NonNull
    public ApiCall<TestReviewRemote> reviewTestAttempt(
            long attemptId,
            @NonNull String filter
    ) {
        return call(
                "GET attempts/" + attemptId + "/review",
                true,
                true,
                () -> api.reviewTestAttempt(attemptId, filter)
        );
    }

    // ================================================================= helper

    /** {@code PUT /flashcards/cards/{id}/images/{side}} - {@code side}: front|back; server trả 204. */
    @NonNull
    public ApiCall<Void> putFlashcardImage(long cardId, @NonNull String side, @NonNull byte[] jpeg) {
        return call(
                "PUT flashcards/cards/" + cardId + "/images/" + side,
                true,
                false,
                () -> api.putFlashcardImage(
                        cardId, side, RequestBody.create(jpeg, MediaType.parse("image/jpeg")))
        );
    }

    /** {@code DELETE /flashcards/cards/{id}/images/{side}} - server trả 204. */
    @NonNull
    public ApiCall<Void> deleteFlashcardImage(long cardId, @NonNull String side) {
        return call(
                "DELETE flashcards/cards/" + cardId + "/images/" + side,
                true,
                false,
                () -> api.deleteFlashcardImage(cardId, side)
        );
    }

    /**
     * {@code GET /flashcards/cards/{id}/images/{side}} - blocking, gọi từ luồng nền.
     *
     * <p>Trả về null khi thẻ không có ảnh hoặc có lỗi: ảnh chỉ để minh họa nên
     * không dùng đường refresh token của {@link ApiCall}.
     */
    @Nullable
    public byte[] flashcardImageBytes(long cardId, @NonNull String side) {
        try {
            retrofit2.Response<okhttp3.ResponseBody> response =
                    api.flashcardImage(cardId, side).execute();
            okhttp3.ResponseBody body = response.body();
            if (!response.isSuccessful() || body == null) {
                return null;
            }
            try (okhttp3.ResponseBody opened = body) {
                if (opened.contentLength() > 2L * 1024 * 1024) {
                    return null;
                }
                return opened.bytes();
            }
        } catch (java.io.IOException | RuntimeException e) {
            return null;
        }
    }

    // ================================================================ avatar

    /** {@code PUT /users/me/avatar} - body là byte ảnh, trả về hồ sơ mới. */
    @NonNull
    public ApiCall<User> putAvatar(@NonNull byte[] jpeg) {
        return call(
                "PUT users/me/avatar",
                true,
                true,
                () -> api.putAvatar(RequestBody.create(jpeg, MediaType.parse("image/jpeg")))
        );
    }

    /** {@code DELETE /users/me/avatar} - trả về hồ sơ mới. */
    @NonNull
    public ApiCall<User> deleteAvatar() {
        return call(
                "DELETE users/me/avatar",
                true,
                true,
                api::deleteAvatar
        );
    }

    /**
     * {@code GET /users/{id}/avatar} - blocking, gọi từ luồng nền. Null khi người đó chưa có ảnh
     * hoặc có lỗi: ảnh chỉ để trang trí nên không dùng đường refresh token của {@link ApiCall}.
     */
    @Nullable
    public byte[] avatarBytes(long userId) {
        try {
            retrofit2.Response<okhttp3.ResponseBody> response = api.avatar(userId).execute();
            okhttp3.ResponseBody body = response.body();
            if (!response.isSuccessful() || body == null) {
                return null;
            }
            try (okhttp3.ResponseBody opened = body) {
                if (opened.contentLength() > 2L * 1024 * 1024 + 16) {
                    return null;
                }
                return opened.bytes();
            }
        } catch (java.io.IOException | RuntimeException e) {
            return null;
        }
    }

    // ================================================================ meeting

    /** {@code POST /meetings/token} - tên phòng chỉ gồm chữ, số, '-' và '_'. */
    @NonNull
    public ApiCall<com.doan.studyy.data.model.MeetingGrant> meetingToken(
            @NonNull String room, @Nullable String displayName) {
        com.doan.studyy.core.network.body.MeetingTokenBody body =
                new com.doan.studyy.core.network.body.MeetingTokenBody(room, displayName);
        return call("POST meetings/token", true, true, () -> api.meetingToken(body));
    }

    @NonNull
    public ApiCall<com.doan.studyy.data.model.MeetingRoomInfo> meetingRoom(long groupId) {
        return call("GET meetings/rooms/" + groupId, true, true, () -> api.meetingRoom(groupId));
    }

    @NonNull
    public ApiCall<Void> registerDevice(@NonNull String token) {
        com.doan.studyy.core.network.body.DeviceTokenBody body =
                new com.doan.studyy.core.network.body.DeviceTokenBody(token);
        return call("POST groups/devices", true, false, () -> api.registerDevice(body));
    }

    @NonNull
    public ApiCall<Void> unregisterDevice(@NonNull String token) {
        com.doan.studyy.core.network.body.DeviceTokenBody body =
                new com.doan.studyy.core.network.body.DeviceTokenBody(token);
        return call("POST groups/devices/unregister", true, false, () -> api.unregisterDevice(body));
    }

    // ================================================================= nhóm

    @NonNull
    public ApiCall<List<com.doan.studyy.data.model.GroupRemote>> groups(
            boolean mine, @Nullable String query) {
        return call("GET groups", true, true, () -> api.groups(mine, query));
    }

    @NonNull
    public ApiCall<com.doan.studyy.data.model.GroupRemote> group(long id) {
        return call("GET groups/" + id, true, true, () -> api.group(id));
    }

    @NonNull
    public ApiCall<com.doan.studyy.data.model.GroupRemote> createGroup(
            @NonNull String name, @Nullable String description, @Nullable Integer max,
            @Nullable String password, @Nullable String displayName) {
        com.doan.studyy.core.network.body.CreateGroupBody body =
                new com.doan.studyy.core.network.body.CreateGroupBody(
                        name, description, max, password, displayName);
        return call("POST groups", true, true, () -> api.createGroup(body));
    }

    @NonNull
    public ApiCall<com.doan.studyy.data.model.GroupRemote> joinGroup(
            long id, @Nullable String password, @Nullable String displayName) {
        com.doan.studyy.core.network.body.JoinGroupBody body =
                new com.doan.studyy.core.network.body.JoinGroupBody(null, password, displayName);
        return call("POST groups/" + id + "/join", true, true, () -> api.joinGroup(id, body));
    }

    @NonNull
    public ApiCall<com.doan.studyy.data.model.GroupRemote> joinGroupByCode(
            @NonNull String code, @Nullable String password, @Nullable String displayName) {
        com.doan.studyy.core.network.body.JoinGroupBody body =
                new com.doan.studyy.core.network.body.JoinGroupBody(code, password, displayName);
        return call("POST groups/join-by-code", true, true, () -> api.joinGroupByCode(body));
    }

    @NonNull
    public ApiCall<Void> leaveGroup(long id) {
        return call("POST groups/" + id + "/leave", true, false, () -> api.leaveGroup(id));
    }

    @NonNull
    public ApiCall<List<com.doan.studyy.data.model.GroupMemberRemote>> groupMembers(long id) {
        return call("GET groups/" + id + "/members", true, true, () -> api.groupMembers(id));
    }

    @NonNull
    public ApiCall<List<com.doan.studyy.data.model.GroupBlockRemote>> groupBlocks(long id) {
        return call("GET groups/" + id + "/blocks", true, true, () -> api.groupBlocks(id));
    }

    @NonNull
    public ApiCall<Void> blockGroupMember(long id, long userId) {
        com.doan.studyy.core.network.body.GroupBlockBody body =
                new com.doan.studyy.core.network.body.GroupBlockBody(userId);
        return call("POST groups/" + id + "/blocks", true, false,
                () -> api.blockGroupMember(id, body));
    }

    @NonNull
    public ApiCall<Void> unblockGroupMember(long id, long userId) {
        return call("DELETE groups/" + id + "/blocks/" + userId, true, false,
                () -> api.unblockGroupMember(id, userId));
    }

    @NonNull
    public ApiCall<List<com.doan.studyy.data.model.GroupMessageRemote>> groupMessages(
            long id, @Nullable Long after) {
        return call("GET groups/" + id + "/messages", true, true,
                () -> api.groupMessages(id, after));
    }

    @NonNull
    public ApiCall<com.doan.studyy.data.model.GroupMessageRemote> sendGroupMessage(
            long id, @NonNull String content) {
        com.doan.studyy.core.network.body.GroupMessageBody body =
                new com.doan.studyy.core.network.body.GroupMessageBody(content);
        return call("POST groups/" + id + "/messages", true, true,
                () -> api.sendGroupMessage(id, body));
    }

    @NonNull
    public ApiCall<com.doan.studyy.data.model.GroupMessageRemote> sendGroupFile(
            long id, @NonNull String filename, @Nullable String caption,
            @NonNull String contentType, @NonNull byte[] content) {
        MediaType type = MediaType.parse(contentType);
        return call("POST groups/" + id + "/messages/files", true, true,
                () -> api.sendGroupFile(id, filename, caption, RequestBody.create(
                        content, type == null
                                ? MediaType.parse("application/octet-stream") : type)));
    }

    @NonNull
    public ApiCall<com.doan.studyy.data.model.GroupMessageRemote> recallGroupMessage(
            long id, long messageId) {
        return call("DELETE groups/" + id + "/messages/" + messageId, true, true,
                () -> api.recallGroupMessage(id, messageId));
    }

    /** Tải tệp đính kèm (tối đa {@code maxBytes}); null nếu lỗi hoặc quá lớn. */
    @Nullable
    public byte[] groupMessageFileBytes(long id, long messageId, long maxBytes) {
        try {
            retrofit2.Response<okhttp3.ResponseBody> response =
                    api.groupMessageFile(id, messageId).execute();
            okhttp3.ResponseBody body = response.body();
            if (!response.isSuccessful() || body == null) {
                return null;
            }
            try (okhttp3.ResponseBody opened = body) {
                if (opened.contentLength() > maxBytes) {
                    return null;
                }
                return opened.bytes();
            }
        } catch (java.io.IOException | RuntimeException e) {
            return null;
        }
    }

    /**
     * Khởi tạo instance call có kiểu generic để nhận các request.
     *
     * @param <T> kiểu dữ liệu trả về của request
     * @param description mô tả endpoint của request
     * @param requiresAuth có yêu cầu đăng nhập hay không
     * @param expectsData có yêu cầu server trả về dữ liệu hay không
     * @param factory hàm tạo request
     * @return call đã được cấu hình
     */
    @NonNull
    private static <T> ApiCall<T> call(
            @NonNull
            String description,
            boolean requiresAuth,
            boolean expectsData,
            @NonNull
            ApiCall.Factory<T> factory
    ) {
        return new ApiCall<>(factory, description, requiresAuth, expectsData);
    }
}
