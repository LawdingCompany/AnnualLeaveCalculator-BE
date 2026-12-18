package com.lawding.stats.service;

import com.lawding.global.common.enums.Platform;
import java.time.LocalDate;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 일별 통계 집계 진입점 (CALCULATE · CALENDAR_DAU).
 * <p>
 * 집계는 부가 기능이므로 어떤 실패(DB 장애·제약 위반 등)도 본 API 응답으로 전파하지 않습니다.
 * 모든 예외는 이 클래스에서 삼키고 경고 로그만 남깁니다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DailyStatsService {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private final DailyStatsWriter dailyStatsWriter;

    /** POST /annual-leaves/calculate 요청 1건을 CALCULATE 통계에 +1 (X-Platform 헤더 기준) */
    public void recordCalculate(String platformHeader) {
        try {
            Platform platform = Platform.from(platformHeader);
            if (platform == null) {
                return;
            }
            dailyStatsWriter.incrementCalculate(todayKst(), platform);
        } catch (Exception e) {
            log.warn(
                "[daily-stats] CALCULATE 집계 실패 (계산 응답에는 영향 없음): platform={}, cause={}",
                platformHeader, e.toString());
        }
    }

    /** 로그인 사용자의 인증 API 요청을 CALENDAR_DAU 에 반영 (하루 첫 요청만 1회 카운트) */
    public void recordCalendarDau(Long userId, String platformHeader) {
        try {
            Platform platform = Platform.from(platformHeader);
            if (userId == null || platform == null) {
                return;
            }
            dailyStatsWriter.recordCalendarDau(todayKst(), userId, platform);
        } catch (Exception e) {
            log.warn(
                "[daily-stats] CALENDAR_DAU 집계 실패 (요청 응답에는 영향 없음): userId={}, platform={}, cause={}",
                userId, platformHeader, e.toString());
        }
    }

    private LocalDate todayKst() {
        return LocalDate.now(KST);
    }
}
