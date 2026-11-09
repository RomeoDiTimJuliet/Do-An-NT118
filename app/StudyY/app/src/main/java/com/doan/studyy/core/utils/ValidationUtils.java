package com.doan.studyy.core.utils;

public final class ValidationUtils {

    private ValidationUtils() {}

    // Checks if string contains only numeric digits (0-9)
    public static boolean isAllDigits(String input) {
        return input != null && input.matches("^\\d+$");
    }

    // Validates 10-digit Vietnamese mobile phone number (03, 05, 07, 08, 09)
    public static boolean isValidVietnamesePhoneNumber(String phone) {
        return phone != null && phone.matches("^0[35789]\\d{8}$");
    }

    // Validates standard Gmail address (case-insensitive)
    public static boolean isValidGmail(String email) {
        return email != null && email.matches("(?i)^[A-Za-z0-9._%+-]+@gmail\\.com$");
    }

    // Validates username/contact: checks VN phone if all digits, otherwise checks Gmail
    public static boolean isValidUsernameOrContact(String input) {
        if (input == null || input.trim().isEmpty()) return false;
        String trimmed = input.trim();
        return isAllDigits(trimmed) ? isValidVietnamesePhoneNumber(trimmed) : isValidGmail(trimmed);
    }

    // Checks if password and confirmPassword are non-null and equal
    public static boolean isPasswordMatching(String password, String confirmPassword) {
        return password != null && password.equals(confirmPassword);
    }
}
