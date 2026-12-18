package com.lawding.stats.service;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.lawding.global.common.enums.Platform;
import com.lawding.stats.repository.DailyActiveUserRepository;
import com.lawding.stats.repository.DailyStatsRepository;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * DailyStatsWriter — 플랫폼별 +1 컬럼 선택과 CALENDAR_DAU 중복 방지 로직 검증.
 */
class DailyStatsWriterTest {

    private static final LocalDate DATE = LocalDate.of(2026, 12, 18);

    private final DailyStatsRepository dailyStatsRepository = mock(DailyStatsRepository.class);
    private final DailyActiveUserRepository dailyActiveUserRepository =
        mock(DailyActiveUserRepository.class);
    private final DailyStatsWriter writer =
        new DailyStatsWriter(dailyStatsRepository, dailyActiveUserRepository);

    @Test
    @DisplayName("CALCULATE: 플랫폼에 해당하는 컬럼만 1로 upsert 를 호출한다")
    void incrementCalculateByPlatform() {
        writer.incrementCalculate(DATE, Platform.WEB);
        writer.incrementCalculate(DATE, Platform.IOS);
        writer.incrementCalculate(DATE, Platform.ANDROID);

        verify(dailyStatsRepository).upsertIncrement("2026-12-18", "CALCULATE", 1, 0, 0);
        verify(dailyStatsRepository).upsertIncrement("2026-12-18", "CALCULATE", 0, 1, 0);
        verify(dailyStatsRepository).upsertIncrement("2026-12-18", "CALCULATE", 0, 0, 1);
        verifyNoInteractions(dailyActiveUserRepository);
    }

    @Test
    @DisplayName("CALENDAR_DAU: 출석부 INSERT 결과가 1행이면 그때만 +1 한다")
    void calendarDauIncrementsOnFirstVisit() {
        when(dailyActiveUserRepository.insertIfAbsent("2026-12-18", 42L)).thenReturn(1);

        writer.recordCalendarDau(DATE, 42L, Platform.IOS);

        verify(dailyStatsRepository).upsertIncrement("2026-12-18", "CALENDAR_DAU", 0, 1, 0);
    }

    @Test
    @DisplayName("CALENDAR_DAU 중복 방지: 같은 유저가 같은 날 다시 오면(INSERT 0행) +1 하지 않는다")
    void calendarDauDoesNotIncrementOnDuplicateVisit() {
        when(dailyActiveUserRepository.insertIfAbsent("2026-12-18", 42L))
            .thenReturn(1)   // 첫 요청: 출석부에 새 행 삽입
            .thenReturn(0);  // 같은 날 두 번째 요청: ON CONFLICT DO NOTHING → 0행

        writer.recordCalendarDau(DATE, 42L, Platform.IOS);
        writer.recordCalendarDau(DATE, 42L, Platform.IOS);
        writer.recordCalendarDau(DATE, 42L, Platform.ANDROID);

        verify(dailyStatsRepository).upsertIncrement("2026-12-18", "CALENDAR_DAU", 0, 1, 0);
        verify(dailyStatsRepository, never())
            .upsertIncrement("2026-12-18", "CALENDAR_DAU", 0, 0, 1);
    }
}
