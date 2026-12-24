package com.doan.studyy.core.network;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

/**
 * Một {@link Gson} duy nhất cho cả app.
 *
 * <p>Vì sao không tạo {@code new Gson()} ở mọi nơi: cấu hình (tên trường nào
 * được bỏ qua, định dạng ngày tháng) phải giống nhau giữa tầng network và các
 * test, nếu không cùng một payload sẽ cho ra kết quả khác nhau.
 *
 * <p>Gson mặc định <strong>bỏ qua trường null</strong> khi serialize, và đó là hành vi
 * được dùng: {@code currentPassword} của {@code /auth/password/change} phải
 * biến mất hoàn toàn với tài khoản Google chưa đặt mật khẩu, còn
 * {@code lastName}/{@code firstName} của {@code /auth/oauth/google/phone}
 * cũng vậy. Không bật {@code serializeNulls()} — bật lên sẽ gửi
 * {@code "currentPassword":null} và backend từ chối.
 */
public final class GsonFactory {

    private static final Gson GSON = new GsonBuilder()
            .disableHtmlEscaping()
            .create();

    private GsonFactory() {
        throw new AssertionError("No instance for GsonFactory");
    }

    public static Gson get() {
        return GSON;
    }
}
