package com.healthtracker.api.dto.account;

public record ResetPasswordRequest(String email, String code, String newPassword, String confirmPassword) {
}
