package com.example.demo.dto;

import java.util.List;

/**
 * recoveryCodes chi tra ve DUY NHAT MOT LAN trong response nay.
 * Server chi luu BCrypt hash, khong the hien thi lai.
 */
public record TotpConfirmResponse(
        boolean totpEnabled,
        boolean phoneVerified,
        List<String> recoveryCodes
) {
}