package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;

public final class PasskeyDTO {

    private PasskeyDTO() {}

    /**
     * Tra ve cho app khi xin tao / dang nhap bang ma khoa.
     *
     * requestId: dinh danh yeu cau dang cho tren server (dung mot lan, het han
     * sau vai phut). App gui lai nguyen gia tri nay o buoc finish.
     *
     * options: chuoi JSON cua PublicKeyCredentialCreationOptions (dang ky) hoac
     * PublicKeyCredentialRequestOptions (dang nhap), dua thang cho Credential
     * Manager (CreatePublicKeyCredentialRequest / GetPublicKeyCredentialOption).
     */
    public record PasskeyOptionsResponse(
            String requestId,
            String options
    ) {
    }

    /**
     * credential: chuoi JSON registrationResponseJson do Credential Manager tra ve.
     * name: ten goi nho do nguoi dung dat (tuy chon).
     */
    public record PasskeyRegisterFinishRequest(

            @NotBlank(message = "Thiếu mã yêu cầu")
            @Size(max = 100, message = "Mã yêu cầu không hợp lệ")
            String requestId,

            @NotBlank(message = "Thiếu dữ liệu mã khóa")
            @Size(max = 20000, message = "Dữ liệu mã khóa quá dài")
            String credential,

            @Size(max = 100, message = "Tên mã khóa tối đa 100 ký tự")
            String name

    ) {
    }

    /**
     * credential: chuoi JSON authenticationResponseJson do Credential Manager
     * tra ve.
     */
    public record PasskeyLoginFinishRequest(

            @NotBlank(message = "Thiếu mã yêu cầu")
            @Size(max = 100, message = "Mã yêu cầu không hợp lệ")
            String requestId,

            @NotBlank(message = "Thiếu dữ liệu mã khóa")
            @Size(max = 20000, message = "Dữ liệu mã khóa quá dài")
            String credential

    ) {
    }

    /** Thong tin mot ma khoa de hien thi (khong lo khoa hay credential id). */
    public record PasskeyInfo(
            Long id,
            String name,
            OffsetDateTime createdAt,
            OffsetDateTime lastUsedAt
    ) {
    }
}
