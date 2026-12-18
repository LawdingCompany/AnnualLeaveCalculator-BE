package com.lawding.stats.service;

import com.lawding.global.common.enums.Platform;
import com.lawding.stats.model.StatType;
import com.lawding.stats.repository.DailyActiveUserRepository;
import com.lawding.stats.repository.DailyStatsRepository;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 일별 통계 쓰기 트랜잭션 경계.
 * <p>
 * 예외 격리(try-catch)는 호출자인 {@link DailyStatsService} 가 이 빈의 프록시 바깥에서 담당합니다.
 * (트랜잭션 커밋 시점에 난 오류까지 잡아 본 API 응답에 영향을 주지 않기 위함)
 */
@Component
@RequiredArgsConstructor
public class DailyStatsWriter {

    private final DailyStatsRepository dailyStatsRepository;
    private final DailyActiveUserRepository dailyActiveUserRepository;

    /** CALCULATE: 계산 요청 1건당 해당 플랫폼 컬럼 +1 */
    @Transactional
    public void incrementCalculate(LocalDate date, Platform platform) {
        increment(date, StatType.CALCULATE, platform);
    }

    /**
     * CALENDAR_DAU: 오늘 처음 방문한 유저일 때만(출석부 INSERT 결과 1행) 해당 플랫폼 컬럼 +1.
     * 같은 날 두 번째 이후 요청은 INSERT 결과가 0행이라 카운트하지 않습니다.
     */
    @Transactional
    public void recordCalendarDau(LocalDate date, Long userId, Platform platform) {
        int inserted = dailyActiveUserRepository.insertIfAbsent(date.toString(), userId);
        if (inserted == 1) {
            increment(date, StatType.CALENDAR_DAU, platform);
        }
    }

    private void increment(LocalDate date, StatType statType, Platform platform) {
        dailyStatsRepository.upsertIncrement(
            date.toString(),
            statType.name(),
            platform == Platform.WEB ? 1 : 0,
            platform == Platform.IOS ? 1 : 0,
            platform == Platform.ANDROID ? 1 : 0
        );
    }
}
