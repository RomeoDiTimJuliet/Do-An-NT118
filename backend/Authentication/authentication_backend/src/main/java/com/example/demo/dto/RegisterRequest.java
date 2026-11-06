
package com.example.demo.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Pattern;

public record RegisterRequest(

        @NotBlank(message = "Họ không được để trống")
        @Size(max = 100)
        String lastName,

        @NotBlank(message = "Tên không được để trống")
        @Size(max = 100)
        String firstName,

        @NotBlank(message = "Số điện thoại không được để trống")
        @Size(max = 20)
        @Pattern (
                regexp = "^0[35789]\\d{8}$",
                message = "Số điện thoại không hợp lệ"
        )
        String phoneNumber,

        @NotBlank(message = "Mật khẩu không được để trống")
        @Size(min = 8, max = 72)
        String password,

        @NotBlank(message = "Vui lòng xác nhận mật khẩu")
        String confirmPassword,

        @AssertTrue(message = "Bạn chưa chấp nhận điều khoản sử dụng")
        boolean acceptedTerms

) {}
