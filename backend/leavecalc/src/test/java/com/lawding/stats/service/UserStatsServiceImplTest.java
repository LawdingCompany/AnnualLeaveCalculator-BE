package com.lawding.stats.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lawding.stats.dto.DailyStatsDto;
import com.lawding.stats.model.DailyStats;
import com.lawding.stats.repository.DailyStatsRepository;
import com.lawding.stats.service.impl.UserStatsServiceImpl;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * GET /stats 조회 로직 — statType 기본값(CALCULATE)·ALL·CALENDAR_DAU·오값 검증.
 */
class UserStatsServiceImplTest {

    private final DailyStatsRepository repository = mock(DailyStatsRepository.class);
    private final UserStatsServiceImpl service = new UserStatsServiceImpl(repository);

    private DailyStats row(String date, String statType, int web, int ios, int android) {
        DailyStats stats = new DailyStats();
        stats.setRecordDate(date);
        stats.setStatType(statType);
        stats.setWeb(web);
        stats.setIos(ios);
        stats.setAndroid(android);
        return stats;
    }

    @Test
    @DisplayName("statType 을 생략하면 기존처럼 CALCULATE 를 조회한다")
    void defaultsToCalculate() {
        when(repository.findByStatTypeOrderByRecordDateAsc("CALCULATE"))
            .thenReturn(List.of(row("2026-12-17", "CALCULATE", 3, 2, 1)));

        List<DailyStatsDto> result = service.getDailyStats(null);

        assertThat(result).containsExactly(
            new DailyStatsDto(LocalDate.of(2026, 12, 17), "CALCULATE", 3, 2, 1));
        verify(repository).findByStatTypeOrderByRecordDateAsc("CALCULATE");
    }

    @Test
    @DisplayName("statType=calendar_dau(소문자)도 CALENDAR_DAU 를 조회한다")
    void calendarDauCaseInsensitive() {
        when(repository.findByStatTypeOrderByRecordDateAsc("CALENDAR_DAU"))
            .thenReturn(List.of(row("2026-12-17", "CALENDAR_DAU", 0, 4, 1)));

        List<DailyStatsDto> result = service.getDailyStats("calendar_dau");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).statType()).isEqualTo("CALENDAR_DAU");
    }

    @Test
    @DisplayName("statType=ALL 이면 두 구분을 모두 조회한다")
    void allReturnsBothTypes() {
        when(repository.findAllByOrderByRecordDateAscStatTypeAsc()).thenReturn(List.of(
            row("2026-12-17", "CALCULATE", 3, 2, 1),
            row("2026-12-17", "CALENDAR_DAU", 0, 4, 1)
        ));

        List<DailyStatsDto> result = service.getDailyStats("ALL");

        assertThat(result).extracting(DailyStatsDto::statType)
            .containsExactly("CALCULATE", "CALENDAR_DAU");
    }

    @Test
    @DisplayName("허용되지 않은 statType 은 400(IllegalArgumentException)으로 거절한다")
    void rejectsInvalidStatType() {
        assertThatThrownBy(() -> service.getDailyStats("DAU"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("statType 값이 유효하지 않습니다: DAU (허용값: CALCULATE, CALENDAR_DAU, ALL)");
    }
}
