package com.lawding.stats.dto;

import com.lawding.auth.entity.User;
import java.time.LocalDateTime;

public record UserStatsDto(
    Long id,
    String username,
    String email,
    String provider,
    String nickname,
    LocalDateTime lastLoginAt
) {

    public static UserStatsDto from(User user) {
        return new UserStatsDto(
            user.getId(),
            user.getUsername(),
            user.getEmail(),
            user.getProvider(),
            user.getNickname(),
            user.getLastLoginAt()
        );
    }
}
