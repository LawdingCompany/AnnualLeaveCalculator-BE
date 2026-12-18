package com.lawding.annualleave.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.lawding.annualleave.holiday.HolidayCalendarStub;
import com.lawding.annualleave.service.AnnualLeaveCalculationService;
import com.lawding.annualleave.strategy.factory.CalculationStrategyFactory;
import com.lawding.calculationlog.entity.CalculationLog;
import com.lawding.calculationlog.entity.CalculationLogStatus;
import com.lawding.calculationlog.service.CalculationLogService;
import com.lawding.global.alert.CalculationErrorAlerter;
import com.lawding.stats.service.DailyStatsService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.ResponseEntity;

/**
 * 계산 API 가 성공/실패 요청을 calculation_logs 저장 대상으로 넘기는지 검증합니다.
 */
class AnnualLeaveCalculationLogTest {

    private final CalculationLogService calculationLogService = mock(CalculationLogService.class);
    private final DailyStatsService dailyStatsService = mock(DailyStatsService.class);

    private final AnnualLeaveCalculationController controller = new AnnualLeaveCalculationController(
        new AnnualLeaveCalculationService(
            new CalculationStrategyFactory(HolidayCalendarStub.of2024())),
        calculationLogService,
        dailyStatsService,
        mock(CalculationErrorAlerter.class));

    @Test
    @DisplayName("성공 요청은 SUCCESS 로 기록된다")
    void recordsSuccess() {
        ResponseEntity<String> response = controller.calculate(
            "web", null,
            "{\"calculationType\":1,\"hireDate\":\"2024-01-01\",\"referenceDate\":\"2025-01-01\"}");

        assertThat(response.getStatusCode().value()).isEqualTo(200);

        ArgumentCaptor<CalculationLog> captor = ArgumentCaptor.forClass(CalculationLog.class);
        verify(calculationLogService).record(captor.capture());

        CalculationLog saved = captor.getValue();
        assertThat(saved.getStatus()).isEqualTo(CalculationLogStatus.SUCCESS);
        assertThat(saved.getPlatform()).isEqualTo("web");
        assertThat(saved.getCalculationType()).isEqualTo(1);
        assertThat(saved.getHireDate()).isEqualTo("2024-01-01");
        assertThat(saved.getReferenceDate()).isEqualTo("2025-01-01");
        assertThat(saved.getTotalLeaveDays()).isEqualByComparingTo("15.0");
        assertThat(saved.getCalculationId()).isNotBlank();
        assertThat(saved.getRequestJson()).contains("calculationType");
        assertThat(saved.getResponseJson()).contains("calculationDetail");
        assertThat(saved.getErrorMessage()).isNull();
        assertThat(saved.getElapsedMs()).isGreaterThanOrEqualTo(0L);
    }

    @Test
    @DisplayName("성공/실패와 무관하게 calculate 요청은 CALCULATE 통계에 전달된다")
    void recordsCalculateStat() {
        controller.calculate("web", null,
            "{\"calculationType\":1,\"hireDate\":\"2024-01-01\",\"referenceDate\":\"2025-01-01\"}");
        controller.calculate("ios", null, "not-json");

        verify(dailyStatsService).recordCalculate("web");
        verify(dailyStatsService).recordCalculate("ios");
    }

    @Test
    @DisplayName("실패 요청은 FAIL + 에러 메시지로 기록되고 응답은 400 평문 유지")
    void recordsFailure() {
        ResponseEntity<String> response = controller.calculate(
            "ios", null, "{\"calculationType\":3,\"hireDate\":\"2024-01-01\"}");

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody()).isNotBlank();

        ArgumentCaptor<CalculationLog> captor = ArgumentCaptor.forClass(CalculationLog.class);
        verify(calculationLogService).record(captor.capture());

        CalculationLog saved = captor.getValue();
        assertThat(saved.getStatus()).isEqualTo(CalculationLogStatus.FAIL);
        assertThat(saved.getPlatform()).isEqualTo("ios");
        assertThat(saved.getErrorMessage()).isNotBlank();
        assertThat(saved.getResponseJson()).isNull();
    }

    @Test
    @DisplayName("본문 파싱 실패도 FAIL 로 기록된다")
    void recordsParseFailure() {
        ResponseEntity<String> response = controller.calculate("android", null, "not-json");

        assertThat(response.getStatusCode().value()).isEqualTo(400);

        ArgumentCaptor<CalculationLog> captor = ArgumentCaptor.forClass(CalculationLog.class);
        verify(calculationLogService).record(captor.capture());

        CalculationLog saved = captor.getValue();
        assertThat(saved.getStatus()).isEqualTo(CalculationLogStatus.FAIL);
        assertThat(saved.getPlatform()).isEqualTo("android");
        assertThat(saved.getCalculationType()).isNull();
        assertThat(saved.getRequestJson()).isEqualTo("not-json");
    }
}
