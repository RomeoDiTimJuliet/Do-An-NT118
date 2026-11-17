package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;

/** {@code POST /api/v1/users/me/google}: lien ket Google bang ID token. */
public record LinkGoogleRequest(

        @NotBlank(message = "Thiếu Google ID token")
        String idToken

) {
}
