package com.lawding.annualleave.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lawding.annualleave.dto.request.AnnualLeaveRequest;
import com.lawding.annualleave.holiday.HolidayCalendarStub;
import com.lawding.annualleave.service.AnnualLeaveCalculationService;
import com.lawding.annualleave.strategy.factory.CalculationStrategyFactory;
import com.lawding.calculationlog.entity.CalculationLog;
import com.lawding.calculationlog.entity.CalculationLogStatus;
import com.lawding.calculationlog.service.CalculationLogService;
import com.lawding.global.alert.CalculationErrorAlerter;
import com.lawding.stats.service.DailyStatsService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.ResponseEntity;

/**
 * 계산 API 가 "단순 입력 오류는 알림 X, 계산 시스템 오류만 알림 O" 기준대로
 * {@link CalculationErrorAlerter} 를 호출하는지 검증합니다.
 * <p>
 * 기존 응답 스펙(실패 시 400 + 평문 메시지, calculation_logs FAIL 기록)은 그대로 유지되어야 합니다.
 */
class AnnualLeaveCalculationAlertTest {

    private final CalculationLogService calculationLogService = mock(CalculationLogService.class);
    private final DailyStatsService dailyStatsService = mock(DailyStatsService.class);
    private final CalculationErrorAlerter alerter = mock(CalculationErrorAlerter.class);

    private AnnualLeaveCalculationController controller(AnnualLeaveCalculationService service) {
        return new AnnualLeaveCalculationController(
            service, calculationLogService, dailyStatsService, alerter);
    }

    private AnnualLeaveCalculationController realController() {
        return controller(new AnnualLeaveCalculationService(
            new CalculationStrategyFactory(HolidayCalendarStub.of2024())));
    }

    @Nested
    @DisplayName("단순 입력 오류 — 알림을 보내지 않는다")
    class InputErrors {

        @Test
        @DisplayName("지원하지 않는 calculationType")
        void invalidCalculationType() {
            ResponseEntity<String> response = realController().calculate(
                "web", null,
                "{\"calculationType\":3,\"hireDate\":\"2024-01-01\",\"referenceDate\":\"2025-01-01\"}");

            assertThat(response.getStatusCode().value()).isEqualTo(400);
            verify(alerter, never()).alert(any(), any(), anyString(), any(), anyLong());
        }

        @Test
        @DisplayName("날짜 형식 오류")
        void invalidDate() {
            ResponseEntity<String> response = realController().calculate(
                "web", null,
                "{\"calculationType\":1,\"hireDate\":\"2024-13-01\",\"referenceDate\":\"2025-01-01\"}");

            assertThat(response.getStatusCode().value()).isEqualTo(400);
            verify(alerter, never()).alert(any(), any(), anyString(), any(), anyLong());
        }

        @Test
        @DisplayName("JSON이 아닌 본문")
        void notJson() {
            ResponseEntity<String> response = realController().calculate("ios", null, "not-json");

            assertThat(response.getStatusCode().value()).isEqualTo(400);
            verify(alerter, never()).alert(any(), any(), anyString(), any(), anyLong());
        }

        @Test
        @DisplayName("JSON 필드 타입 불일치(calculationType 에 문자열)")
        void wrongFieldType() {
            ResponseEntity<String> response = realController().calculate(
                "web", null,
                "{\"calculationType\":\"abc\",\"hireDate\":\"2024-01-01\",\"referenceDate\":\"2025-01-01\"}");

            assertThat(response.getStatusCode().value()).isEqualTo(400);
            verify(alerter, never()).alert(any(), any(), anyString(), any(), anyLong());
        }

        @Test
        @DisplayName("hireDate 누락 (NPE)")
        void missingHireDate() {
            ResponseEntity<String> response = realController().calculate(
                "web", null,
                "{\"calculationType\":1,\"referenceDate\":\"2025-01-01\"}");

            assertThat(response.getStatusCode().value()).isEqualTo(400);
            verify(alerter, never()).alert(any(), any(), anyString(), any(), anyLong());
        }

        @Test
        @DisplayName("회계연도 방식에서 fiscalYear 누락 (NPE)")
        void missingFiscalYear() {
            ResponseEntity<String> response = realController().calculate(
                "web", null,
                "{\"calculationType\":2,\"hireDate\":\"2024-01-01\",\"referenceDate\":\"2025-01-01\"}");

            assertThat(response.getStatusCode().value()).isEqualTo(400);
            verify(alerter, never()).alert(any(), any(), anyString(), any(), anyLong());
        }

        @Test
        @DisplayName("비정상 근무기간의 endDate 누락 (NPE)")
        void missingNonWorkingPeriodEndDate() {
            ResponseEntity<String> response = realController().calculate(
                "web", null,
                "{\"calculationType\":1,\"hireDate\":\"2024-01-01\",\"referenceDate\":\"2025-01-01\","
                    + "\"nonWorkingPeriods\":[{\"type\":2,\"startDate\":\"2024-02-01\"}]}");

            assertThat(response.getStatusCode().value()).isEqualTo(400);
            verify(alerter, never()).alert(any(), any(), anyString(), any(), anyLong());
        }
    }

    @Nested
    @DisplayName("계산 시스템 오류 — Discord 알림을 보낸다")
    class SystemErrors {

        private AnnualLeaveCalculationController serviceThrowing(Exception error) {
            AnnualLeaveCalculationService service = mock(AnnualLeaveCalculationService.class);
            when(service.calculate(any())).thenThrow(error);
            return controller(service);
        }

        @Test
        @DisplayName("IllegalStateException 은 알림을 보내고, 응답은 400 평문과 FAIL 기록을 유지한다")
        void alertsOnIllegalStateException() {
            ResponseEntity<String> response = serviceThrowing(
                new IllegalStateException("Invalid annual leave calculation response"))
                .calculate("web", null,
                    "{\"calculationType\":1,\"hireDate\":\"2024-01-01\",\"referenceDate\":\"2025-01-01\"}");

            assertThat(response.getStatusCode().value()).isEqualTo(400);
            assertThat(response.getBody()).isEqualTo("Invalid annual leave calculation response");

            ArgumentCaptor<AnnualLeaveRequest> requestCaptor = ArgumentCaptor.forClass(AnnualLeaveRequest.class);
            verify(alerter).alert(
                any(IllegalStateException.class), requestCaptor.capture(),
                anyString(), eq("web"), anyLong());
            assertThat(requestCaptor.getValue().getHireDate()).isEqualTo("2024-01-01");

            ArgumentCaptor<CalculationLog> logCaptor = ArgumentCaptor.forClass(CalculationLog.class);
            verify(calculationLogService).record(logCaptor.capture());
            assertThat(logCaptor.getValue().getStatus()).isEqualTo(CalculationLogStatus.FAIL);
        }

        @Test
        @DisplayName("DB 접근 오류(DataAccessException)도 알림을 보낸다")
        void alertsOnDataAccessException() {
            ResponseEntity<String> response = serviceThrowing(
                new DataAccessResourceFailureException("database unavailable"))
                .calculate("ios", null,
                    "{\"calculationType\":1,\"hireDate\":\"2024-01-01\",\"referenceDate\":\"2025-01-01\"}");

            assertThat(response.getStatusCode().value()).isEqualTo(400);
            verify(alerter).alert(
                any(DataAccessResourceFailureException.class), any(AnnualLeaveRequest.class),
                anyString(), eq("ios"), anyLong());
        }

        @Test
        @DisplayName("알림 호출이 예외를 던져도 응답은 400 평문 그대로다")
        void alertFailureDoesNotAffectResponse() {
            doThrow(new RuntimeException("alert failure")).when(alerter)
                .alert(any(), any(), anyString(), any(), anyLong());

            ResponseEntity<String> response = serviceThrowing(new IllegalStateException("boom"))
                .calculate("web", null,
                    "{\"calculationType\":1,\"hireDate\":\"2024-01-01\",\"referenceDate\":\"2025-01-01\"}");

            assertThat(response.getStatusCode().value()).isEqualTo(400);
            assertThat(response.getBody()).isEqualTo("boom");
        }
    }
}
