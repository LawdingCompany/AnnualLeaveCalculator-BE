package com.lawding.global.alert;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.lawding.annualleave.dto.request.AnnualLeaveRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class CalculationErrorAlerterTest {

    private final DiscordAlertNotifier notifier = mock(DiscordAlertNotifier.class);
    private final CalculationErrorAlerter alerter = new CalculationErrorAlerter(notifier);

    @Test
    @DisplayName("예외·요청 요약·최상단 스택 프레임을 담은 메시지를 notifier 로 넘긴다")
    void sendsFormattedMessage() {
        AnnualLeaveRequest request = AnnualLeaveRequest.builder()
            .calculationType(2)
            .fiscalYear("03-01")
            .hireDate("2024-01-01")
            .referenceDate("2025-01-01")
            .build();
        Exception error = new IllegalStateException("Invalid annual leave calculation response");

        alerter.alert(error, request, "req-1", "web", 25L);

        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(notifier).send(captor.capture());
        String message = captor.getValue();

        assertThat(message).contains("requestId: req-1");
        assertThat(message).contains("platform: web");
        assertThat(message).contains(
            "calculationType=2, hireDate=2024-01-01, referenceDate=2025-01-01, fiscalYear=03-01");
        assertThat(message).contains(
            "java.lang.IllegalStateException: Invalid annual leave calculation response");
        assertThat(message).contains("elapsedMs: 25ms");
        // 예외를 만든 이 테스트 메서드가 최상단 스택 프레임이어야 합니다.
        assertThat(message).containsPattern(
            "CalculationErrorAlerterTest\\.sendsFormattedMessage\\(CalculationErrorAlerterTest\\.java:\\d+\\)");
    }

    @Test
    @DisplayName("요청이 null 이어도 요청 요약을 - 로 채워 보낸다")
    void handlesNullRequest() {
        Exception error = new NullPointerException("body is null");

        alerter.alert(error, null, "req-2", "ios", 7L);

        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(notifier).send(captor.capture());
        String message = captor.getValue();

        assertThat(message).contains("calculationType=-, hireDate=-, referenceDate=-, fiscalYear=-");
        assertThat(message).contains("java.lang.NullPointerException: body is null");
    }

    @Test
    @DisplayName("notifier 가 예외를 던져도 계산 요청 쪽으로 전파하지 않는다")
    void swallowsNotifierFailure() {
        doThrow(new RuntimeException("notifier down")).when(notifier).send(anyString());

        assertThatCode(() -> alerter.alert(
            new IllegalStateException("boom"), null, "req-3", "web", 1L))
            .doesNotThrowAnyException();
    }
}
