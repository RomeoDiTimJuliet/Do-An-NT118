package com.doan.studyy.core.network;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

/**
 * Mot {@link Gson} duy nhat cho ca app.
 *
 * <p>Vi sao khong tao {@code new Gson()} o moi noi: cau hinh (ten truong nao
 * duoc bo qua, dinh dang ngay thang) phai giong nhau giua tang network va cac
 * test, neu khong cung mot payload se cho ra ket qua khac nhau.
 *
 * <p>Gson mac dinh **bo qua truong null** khi serialize, va do la hanh vi
 * duoc dung: {@code currentPassword} cua {@code /auth/password/change} phai
 * bien mat hoan toan voi tai khoan Google chua dat mat khau, con
 * {@code lastName}/{@code firstName} cua {@code /auth/oauth/google/phone}
 * cung vay. Khong bat {@code serializeNulls()} — bat len se gui
 * {@code "currentPassword":null} va backend tu choi.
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
