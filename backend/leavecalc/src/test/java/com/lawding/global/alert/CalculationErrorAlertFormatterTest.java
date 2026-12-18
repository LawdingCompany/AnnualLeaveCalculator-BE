package com.lawding.global.alert;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CalculationErrorAlertFormatterTest {

    /** 2026-12-18 06:45:12.345 UTC = 2026-12-18 15:45:12.345 KST */
    private static final Instant FIXED_TIME = Instant.parse("2026-12-18T06:45:12.345Z");

    private static CalculationErrorAlert alert(
        String requestId,
        String platform,
        Integer calculationType,
        String hireDate,
        String referenceDate,
        String fiscalYear,
        String exceptionClass,
        String exceptionMessage,
        String topFrame,
        long elapsedMs
    ) {
        return new CalculationErrorAlert(
            FIXED_TIME, requestId, platform, calculationType, hireDate, referenceDate, fiscalYear,
            exceptionClass, exceptionMessage, topFrame, elapsedMs);
    }

    @Test
    @DisplayName("KST 시각·requestId·platform·요청 요약·예외·최상단 프레임·elapsedMs 를 한국어 메시지로 만든다")
    void formatsAllFields() {
        CalculationErrorAlert alert = alert(
            "req-123", "web", 1, "2024-01-01", "2025-01-01", null,
            "java.lang.IllegalStateException", "Invalid annual leave calculation response",
            "com.lawding.annualleave.service.AnnualLeaveCalculationService.validate(AnnualLeaveCalculationService.java:47)",
            12L);

        String message = CalculationErrorAlertFormatter.format(alert);

        assertThat(message).contains("[LawDing] 연차 계산 시스템 오류");
        assertThat(message).contains("시각: 2026-12-18 15:45:12.345 KST");
        assertThat(message).contains("requestId: req-123");
        assertThat(message).contains("platform: web");
        assertThat(message).contains(
            "calculationType=1, hireDate=2024-01-01, referenceDate=2025-01-01, fiscalYear=-");
        assertThat(message).contains(
            "java.lang.IllegalStateException: Invalid annual leave calculation response");
        assertThat(message).contains(
            "최상단 프레임: com.lawding.annualleave.service.AnnualLeaveCalculationService.validate(AnnualLeaveCalculationService.java:47)");
        assertThat(message).contains("elapsedMs: 12ms");
    }

    @Test
    @DisplayName("요청 정보가 없는 경우에도 null 대신 - 로 표시한다")
    void handlesNullFields() {
        CalculationErrorAlert alert = alert(
            null, null, null, null, null, null,
            "java.lang.RuntimeException", null, null, 0L);

        String message = CalculationErrorAlertFormatter.format(alert);

        assertThat(message).contains("requestId: -");
        assertThat(message).contains("platform: -");
        assertThat(message).contains("calculationType=-, hireDate=-, referenceDate=-, fiscalYear=-");
        assertThat(message).contains("예외: java.lang.RuntimeException\n");
        assertThat(message).contains("최상단 프레임: -");
        assertThat(message).contains("elapsedMs: 0ms");
        assertThat(message).doesNotContain("null");
    }

    @Test
    @DisplayName("여러 줄 예외 메시지는 한 줄로 합치고 너무 길면 줄인다")
    void collapsesAndTruncatesExceptionMessage() {
        String longMessage = "line1\nline2    line3 " + "x".repeat(1000);
        CalculationErrorAlert alert = alert(
            "req-2", "ios", 2, "2024-03-01", "2025-03-01", "01-01",
            "java.lang.IllegalStateException", longMessage, "com.example.Foo.bar(Foo.java:10)", 3L);

        String message = CalculationErrorAlertFormatter.format(alert);

        assertThat(message).doesNotContain("line1\nline2");
        assertThat(message).contains("line1 line2 line3");
        assertThat(message.split("\n", -1)).hasSize(8);
        assertThat(message.length()).isLessThanOrEqualTo(CalculationErrorAlertFormatter.MAX_CONTENT_LENGTH);
        assertThat(message).contains("...");
    }

    @Test
    @DisplayName("메시지가 2000자를 넘으면 2000자 이내로 자르고 끝에 ... 를 붙인다")
    void truncatesToDiscordLimit() {
        // 요청 필드에 매우 긴 값이 들어와 전체 메시지가 2000자를 넘는 상황
        String hugeHireDate = "h".repeat(5000);
        CalculationErrorAlert alert = alert(
            "req-3", "android", 1, hugeHireDate, "2025-01-01", null,
            "java.lang.RuntimeException", "boom", "com.example.Foo.bar(Foo.java:10)", 99L);

        String message = CalculationErrorAlertFormatter.format(alert);

        assertThat(message.length()).isLessThanOrEqualTo(2000);
        assertThat(message).endsWith("...");
        assertThat(message).startsWith("🚨 **[LawDing] 연차 계산 시스템 오류**");
    }

    @Test
    @DisplayName("정확히 2000자면 자르지 않는다")
    void keepsMessageAtExactLimit() {
        String content = "a".repeat(2000);

        String truncated = CalculationErrorAlertFormatter.truncate(content, 2000);

        assertThat(truncated).isEqualTo(content);
        assertThat(truncated).doesNotEndWith("...");
    }

    @Test
    @DisplayName("이모지(서로게이트 쌍) 중간은 자르지 않는다")
    void doesNotSplitSurrogatePair() {
        String content = "a".repeat(1996) + "😀" + "b".repeat(10);

        String truncated = CalculationErrorAlertFormatter.truncate(content, 2000);

        assertThat(truncated.length()).isLessThanOrEqualTo(2000);
        assertThat(truncated).endsWith("...");
        assertThat(truncated).doesNotContain("😀");
        assertThat(truncated).isEqualTo("a".repeat(1996) + "...");
    }
}
