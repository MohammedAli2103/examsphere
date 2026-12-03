package com.examsphere.modules.user.dto;

import com.examsphere.modules.user.entity.User;
import com.examsphere.modules.user.enums.AccountStatus;
import com.examsphere.modules.user.enums.Role;

import java.time.Instant;

public record UserSummaryDto(
        Long id,
        String username,
        String email,
        String fullName,
        Role role,
        AccountStatus status,
        Instant lastLoginAt,
        String institutionalCode
) {
    public static UserSummaryDto from(User user, String institutionalCode) {
        return new UserSummaryDto(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getStatus(),
                user.getLastLoginAt(),
                institutionalCode
        );
    }
}
