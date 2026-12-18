package com.lawding.stats.dto;

import com.lawding.stats.model.DailyStats;
import java.time.LocalDate;
import lombok.Builder;

/**
 * 일별 통계 응답 1행 (GET /stats).
 * 기존 daily_user 응답({@code recordDate, web, ios, android})에 {@code statType} 을 더한 형태로,
 * 기존 클라이언트는 그대로 동작하고 새 관리자 화면은 구분값으로 필터링합니다.
 */
@Builder
public record DailyStatsDto(
    LocalDate recordDate,
    String statType,
    int web,
    int ios,
    int android
) {

    public static DailyStatsDto from(DailyStats dailyStats) {
        return DailyStatsDto.builder()
            .recordDate(LocalDate.parse(dailyStats.getRecordDate()))
            .statType(dailyStats.getStatType())
            .web(dailyStats.getWeb())
            .ios(dailyStats.getIos())
            .android(dailyStats.getAndroid())
            .build();
    }
}
