package com.example.demo.service;

import com.example.demo.entity.AdminAuditLog;
import com.example.demo.repository.AdminAuditLogRepository;

import org.springframework.stereotype.Component;

/** Ghi nhat ky cho cac thao tac quan tri noi dung (flashcard, de, nhom). */
@Component
public class AdminAuditor {

    private final AdminAuditLogRepository repository;

    public AdminAuditor(AdminAuditLogRepository repository) {
        this.repository = repository;
    }

    /** @param target nhan hien o cot "Doi tuong", vd {@code Flashcard #12 "Tu vung"} */
    public void log(String admin, String action, String target, String detail) {
        repository.save(new AdminAuditLog(
                admin == null ? "unknown" : admin,
                action,
                null,
                cut(target, 255),
                cut(detail, 500)));
    }

    private static String cut(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max - 1) + "…";
    }

    /** Nhan tieng Viet cho ma thao tac noi dung; ma la thi tra nguyen. */
    public static String label(String action) {
        if (action == null) {
            return "";
        }
        return switch (action) {
            case "FLASHCARD_SET_CREATED" -> "Tạo bộ flashcard";
            case "FLASHCARD_SET_UPDATED" -> "Sửa bộ flashcard";
            case "FLASHCARD_SET_DELETED" -> "Xóa bộ flashcard";
            case "FLASHCARD_CARD_ADDED" -> "Thêm thẻ";
            case "FLASHCARD_CARD_UPDATED" -> "Sửa thẻ";
            case "FLASHCARD_CARD_REMOVED" -> "Xóa thẻ";
            case "TEST_CREATED" -> "Tạo đề";
            case "TEST_UPDATED" -> "Sửa đề";
            case "TEST_DELETED" -> "Xóa đề";
            case "TEST_QUESTION_ADDED" -> "Thêm câu hỏi";
            case "TEST_QUESTION_UPDATED" -> "Sửa câu hỏi";
            case "TEST_QUESTION_REMOVED" -> "Xóa câu hỏi";
            case "GROUP_CREATED" -> "Tạo nhóm";
            case "GROUP_UPDATED" -> "Sửa nhóm";
            case "GROUP_DELETED" -> "Xóa nhóm";
            case "GROUP_MEMBER_REMOVED" -> "Xóa thành viên nhóm";
            case "GROUP_UNBLOCKED" -> "Bỏ chặn khỏi nhóm";
            default -> action;
        };
    }
}
