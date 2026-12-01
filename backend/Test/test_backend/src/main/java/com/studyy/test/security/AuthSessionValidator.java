package com.studyy.test.security;

import com.studyy.test.exception.AuthServiceUnavailableException;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Component;

import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

@Component
public class AuthSessionValidator {

    private final RestClient restClient;

    public AuthSessionValidator(
            @Value("${app.auth.base-url}")
            String authBaseUrl
    ) {

        this.restClient =
                RestClient
                        .builder()
                        .baseUrl(authBaseUrl)
                        .build();
    }

    /*
     * =========================================================
     * VALIDATE AUTH SESSION
     * =========================================================
     *
     * JWT hợp lệ chưa đủ.
     *
     * Ta gọi Auth Service:
     *
     * GET /api/v1/auth/me
     *
     * với chính Bearer Access Token.
     *
     * Nếu Auth trả 2xx:
     *      session vẫn active.
     *
     * Nếu Auth trả 401 / 403:
     *      token/session không còn hợp lệ.
     *
     * Nếu Auth Service bị down:
     *      trả lỗi dependency riêng.
     */

    public boolean isSessionActive(
            String accessToken
    ) {

        try {

            restClient
                    .get()
                    .uri("/api/v1/auth/me")
                    .header(
                            HttpHeaders.AUTHORIZATION,
                            "Bearer " + accessToken
                    )
                    .retrieve()
                    .toBodilessEntity();

            return true;

        } catch (
                HttpClientErrorException exception
        ) {

            /*
             * 401:
             * token/session không hợp lệ.
             *
             * 403:
             * Auth từ chối quyền truy cập.
             */
            if (
                    exception.getStatusCode()
                            == HttpStatus.UNAUTHORIZED
                            ||
                            exception.getStatusCode()
                                    == HttpStatus.FORBIDDEN
            ) {

                return false;
            }

            throw new AuthServiceUnavailableException();

        } catch (
                HttpServerErrorException
                |
                ResourceAccessException exception
        ) {

            /*
             * Auth Service 5xx hoặc không kết nối được.
             *
             * Đây không phải lỗi user.
             */
            throw new AuthServiceUnavailableException();
        }
    }
}