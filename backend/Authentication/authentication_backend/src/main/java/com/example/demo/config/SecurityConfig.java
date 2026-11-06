package com.example.demo.config;

import com.example.demo.repository.AuthSessionRepository;
import com.example.demo.service.JwtService;
import com.example.demo.security.JwtAuthenticationFilter;

import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;


import jakarta.servlet.http.HttpServletResponse;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtService jwtService,
            AuthSessionRepository authSessionRepository
    ) throws Exception {

        http
                // Tắt CSRF cho REST API sử dụng Bearer Token
                .csrf(AbstractHttpConfigurer::disable)

                // Không sử dụng HTTP Session để lưu đăng nhập
                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                // Tắt form đăng nhập mặc định
                .formLogin(AbstractHttpConfigurer::disable)

                // Tắt HTTP Basic Authentication
                .httpBasic(AbstractHttpConfigurer::disable)

                // Phân quyền truy cập API
                .authorizeHttpRequests(auth -> auth

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/auth/register",
                                "/api/v1/auth/login",
                                "/api/v1/auth/refresh",
                                "/api/v1/auth/logout",
                                "/api/v1/auth/otp/send",
                                "/api/v1/auth/otp/verify",
                                "/api/v1/auth/password/forgot",
                                "/api/v1/auth/password/reset"
                        ).permitAll()

                        // Cac endpoint khac phai duoc xac thuc
                        .anyRequest().authenticated()
                )

                //Xử lý khi chưa được xác thực
                .exceptionHandling(exception ->
                        exception.authenticationEntryPoint(
                                (request, response, authException) -> {

                                    response.setStatus(
                                            HttpServletResponse.SC_UNAUTHORIZED
                                    );

                                    response.setContentType(
                                            "application/json;charset=UTF-8"
                                    );

                                    response.getWriter().write(
                                            "{\"success\":false,"
                                                    + "\"message\":\"Chưa được xác thực\","
                                                    + "\"data\":null}"
                                    );
                                }
                        )
                );

        http.addFilterBefore(
                new JwtAuthenticationFilter(
                        jwtService,
                        authSessionRepository
                ),
                UsernamePasswordAuthenticationFilter.class
        );

        return http.build();
    }
}