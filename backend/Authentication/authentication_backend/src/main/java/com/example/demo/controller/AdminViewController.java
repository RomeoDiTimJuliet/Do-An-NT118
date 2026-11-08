package com.example.demo.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Phuc vu giao dien quan tri tinh nam trong
 * src/main/resources/static/admin/.
 *
 * - "/"                 -> chuyen vao trang quan tri
 * - "/admin" "/admin/"  -> tra ve index.html
 */
@Controller
public class AdminViewController {

    @GetMapping({"/", "/admin", "/admin/"})
    public String adminIndex() {
        return "forward:/admin/index.html";
    }
}
