package com.lawding.stats.controller.admin;

import com.lawding.auth.repository.AuthRepository;
import com.lawding.global.common.dto.response.ApiResponse;
import com.lawding.stats.dto.UserStatsDto;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/admin/users")
public class AdminUserStatsController {

    private final AuthRepository authRepository;

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<List<UserStatsDto>>> getUserStats() {
        List<UserStatsDto> users = authRepository.findAll().stream()
            .map(UserStatsDto::from)
            .toList();
        log.info("가입 사용자 통계 조회 완료: 총 {}명", users.size());
        return ResponseEntity.ok(ApiResponse.ok(users));
    }
}
