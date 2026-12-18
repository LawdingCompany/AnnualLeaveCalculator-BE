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

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/stats")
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
