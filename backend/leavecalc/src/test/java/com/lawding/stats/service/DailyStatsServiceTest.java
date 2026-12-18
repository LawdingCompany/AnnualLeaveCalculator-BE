package com.lawding.stats.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.lawding.global.common.enums.Platform;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * DailyStatsService — X-Platform 헤더 해석, KST 날짜 기준, 예외 격리(try-catch) 검증.
 */
class DailyStatsServiceTest {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private final DailyStatsWriter writer = mock(DailyStatsWriter.class);
    private final DailyStatsService service = new DailyStatsService(writer);

    @Test
    @DisplayName("CALCULATE: X-Platform 헤더(대소문자 무관)를 플랫폼으로 변환해 오늘(KST) +1")
    void recordCalculateByPlatform() {
        service.recordCalculate("iOS");

        verify(writer).incrementCalculate(LocalDate.now(KST), Platform.IOS);
    }

    @Test
    @DisplayName("CALCULATE: 허용되지 않은/빈 플랫폼 헤더는 집계하지 않는다")
    void recordCalculateIgnoresUnknownPlatform() {
        service.recordCalculate("macos");
        service.recordCalculate(null);
        service.recordCalculate(" ");

        verifyNoInteractions(writer);
    }

    @Test
    @DisplayName("CALCULATE: 집계 중 예외가 나도 호출자에게 전파하지 않는다")
    void recordCalculateSwallowsException() {
        doThrow(new RuntimeException("db down"))
            .when(writer).incrementCalculate(any(), any());

        assertThatCode(() -> service.recordCalculate("web")).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("CALENDAR_DAU: 인증된 userId + 플랫폼이면 원장 기록을 위임한다")
    void recordCalendarDau() {
        service.recordCalendarDau(42L, "android");

        verify(writer).recordCalendarDau(eq(LocalDate.now(KST)), eq(42L), eq(Platform.ANDROID));
    }

    @Test
    @DisplayName("CALENDAR_DAU: userId 없거나 플랫폼이 잘못되면 집계하지 않는다")
    void recordCalendarDauIgnoresIncompleteInput() {
        service.recordCalendarDau(null, "ios");
        service.recordCalendarDau(42L, "desktop");

        verifyNoInteractions(writer);
    }

    @Test
    @DisplayName("CALENDAR_DAU: 집계 중 예외가 나도 호출자에게 전파하지 않는다")
    void recordCalendarDauSwallowsException() {
        doThrow(new RuntimeException("db down"))
            .when(writer).recordCalendarDau(any(), any(), any());

        assertThatCode(() -> service.recordCalendarDau(42L, "ios")).doesNotThrowAnyException();
    }
}
