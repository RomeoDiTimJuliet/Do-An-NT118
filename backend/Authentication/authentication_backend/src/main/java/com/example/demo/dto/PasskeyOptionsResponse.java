package com.example.demo.dto;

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
