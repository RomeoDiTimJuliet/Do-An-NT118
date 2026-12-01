package com.studyy.test.security;

import com.studyy.test.dto.response.ApiErrorResponse;
import com.studyy.test.exception.AuthServiceUnavailableException;

import io.jsonwebtoken.JwtException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;

import org.springframework.stereotype.Component;

import org.springframework.web.filter.OncePerRequestFilter;

import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

@Component
public class JwtAuthenticationFilter
        extends OncePerRequestFilter {

    private final JwtService jwtService;

    private final AuthSessionValidator
            authSessionValidator;

    private final ObjectMapper objectMapper;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            AuthSessionValidator authSessionValidator,
            ObjectMapper objectMapper
    ) {

        this.jwtService =
                jwtService;

        this.authSessionValidator =
                authSessionValidator;

        this.objectMapper =
                objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String authorizationHeader =
                request.getHeader(
                        HttpHeaders.AUTHORIZATION
                );

        /*
         * Không có Authorization header.
         *
         * Không authenticate tại đây.
         *
         * SecurityConfig sẽ quyết định:
         *
         * public endpoint -> cho qua
         * protected endpoint -> 401
         */
        if (
                authorizationHeader == null
                        ||
                        !authorizationHeader.startsWith(
                                "Bearer "
                        )
        ) {

            filterChain.doFilter(
                    request,
                    response
            );

            return;
        }

        /*
         * Bỏ phần:
         *
         * "Bearer "
         *
         * để lấy raw access token.
         */
        String token =
                authorizationHeader
                        .substring(7)
                        .trim();

        if (token.isEmpty()) {

            filterChain.doFilter(
                    request,
                    response
            );

            return;
        }

        try {

            /*
             * =================================================
             * STEP 1
             *
             * VERIFY JWT
             * =================================================
             *
             * JwtService kiểm tra:
             *
             * - chữ ký
             * - expiration
             * - type = access
             * - sub = userId
             */

            Long userId =
                    jwtService.extractUserId(
                            token
                    );

            /*
             * =================================================
             * STEP 2
             *
             * VERIFY AUTH SESSION
             * =================================================
             *
             * Token có thể vẫn chưa hết exp,
             * nhưng session đã logout/revoke.
             *
             * Vì vậy hỏi Auth Service.
             */

            boolean sessionActive =
                    authSessionValidator
                            .isSessionActive(
                                    token
                            );

            if (!sessionActive) {

                SecurityContextHolder
                        .clearContext();

                /*
                 * Không set Authentication.
                 *
                 * Protected endpoint sau đó
                 * sẽ bị Spring Security trả 401.
                 */

                filterChain.doFilter(
                        request,
                        response
                );

                return;
            }

            /*
             * =================================================
             * STEP 3
             *
             * CREATE AUTHENTICATED USER
             * =================================================
             */

            AuthenticatedUser user =
                    new AuthenticatedUser(
                            userId
                    );

            UsernamePasswordAuthenticationToken
                    authentication =
                    new UsernamePasswordAuthenticationToken(
                            user,
                            null,
                            Collections.emptyList()
                    );

            authentication.setDetails(
                    new WebAuthenticationDetailsSource()
                            .buildDetails(
                                    request
                            )
            );

            /*
             * Đưa user đã xác thực
             * vào SecurityContext.
             */
            SecurityContextHolder
                    .getContext()
                    .setAuthentication(
                            authentication
                    );

        } catch (
                AuthServiceUnavailableException exception
        ) {

            /*
             * Auth Service down.
             *
             * Không được trả 401,
             * vì đây không phải lỗi user/token.
             *
             * Trả 503 Service Unavailable.
             */

            SecurityContextHolder
                    .clearContext();

            response.setStatus(
                    HttpServletResponse
                            .SC_SERVICE_UNAVAILABLE
            );

            response.setCharacterEncoding(
                    StandardCharsets.UTF_8.name()
            );

            response.setContentType(
                    MediaType.APPLICATION_JSON_VALUE
            );

            ApiErrorResponse body =
                    ApiErrorResponse.of(
                            exception.getMessage()
                    );

            objectMapper.writeValue(
                    response.getOutputStream(),
                    body
            );

            return;

        } catch (
                JwtException
                |
                IllegalArgumentException exception
        ) {

            /*
             * JWT:
             *
             * - sai chữ ký
             * - hết hạn
             * - malformed
             * - không phải access token
             *
             * Không authenticate.
             */

            SecurityContextHolder
                    .clearContext();
        }

        /*
         * Đi tiếp vào SecurityFilterChain.
         */
        filterChain.doFilter(
                request,
                response
        );
    }
}