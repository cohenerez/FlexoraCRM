package com.flexora.backend.dto;

public record ChangePasswordRequest(String currentPassword, String newPassword) {
}
