package com.example.demo.controller;

import com.example.demo.common.ApiResponse;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;

import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Xu ly loi khong luong truoc duoc (500, 404 cua container...).
 *
 * Neu khong co lop nay, Spring Boot se render trang loi mac dinh va -
 * vi request /error khong nam trong chuoi bao mat cua trang quan tri -
 * loi that bi che thanh 401 "Chua duoc xac thuc", rat kho debug.
 *
 * Lop nay tra ve dung envelope {success, message, data} nhu moi API khac.
 */
@RestController
public class ApiErrorController implements ErrorController {

    @RequestMapping("${server.error.path:${error.path:/error}}")
    public ResponseEntity<ApiResponse<Void>> handle(
            HttpServletRequest request
    ) {

        Object attribute = request.getAttribute(
                RequestDispatcher.ERROR_STATUS_CODE
        );

        int status = attribute instanceof Integer value ? value : 500;

        return ResponseEntity
                .status(status)
                .body(new ApiResponse<>(
                        false,
                        messageFor(status),
                        null
                ));
    }

    private static String messageFor(int status) {
        return switch (status) {
            case 400 -> "Yêu cầu không hợp lệ";
            case 401 -> "Chưa được xác thực";
            case 403 -> "Bạn không có quyền truy cập";
            case 404 -> "Không tìm thấy tài nguyên";
            case 405 -> "Phương thức không được hỗ trợ";
            case 429 -> "Quá nhiều yêu cầu, vui lòng thử lại sau";
            default -> "Đã xảy ra lỗi trên máy chủ. Vui lòng thử lại sau.";
        };
    }
}
