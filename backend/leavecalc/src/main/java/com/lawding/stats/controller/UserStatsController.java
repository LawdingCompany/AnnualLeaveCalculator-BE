package com.lawding.stats.controller;

import com.lawding.global.common.dto.response.ApiResponse;
import com.lawding.stats.dto.DailyStatsDto;
import com.lawding.stats.service.UserStatsService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 일별 통계 조회 (daily_stats).
 * 2026-12-18 부터 관리자 경로 {@code /admin/stats} 로도 제공합니다.
 * 외부 공개 경로 {@code api.lawding.net/v1/stats} 는 Nginx 에서 404 로 막고,
 * 관리자 화면은 {@code www.lawding.net/v1/admin/stats} (Basic Auth 뒤)로 호출합니다.
 */
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping({"/admin/stats", "/stats"})
public class UserStatsController {

    private final UserStatsService userStatsService;

    /**
     * 일별 통계 조회.
     *
     * @param statType CALCULATE(기본) / CALENDAR_DAU / ALL
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<DailyStatsDto>>> getDailyStats(
        @RequestParam(value = "statType", required = false, defaultValue = "CALCULATE")
        String statType
    ) {
        List<DailyStatsDto> stats = userStatsService.getDailyStats(statType);
        log.info("일별 통계 조회 완료: statType={}, 총 {}건", statType, stats.size());
        return ResponseEntity.ok(ApiResponse.ok(stats));
    }
}
