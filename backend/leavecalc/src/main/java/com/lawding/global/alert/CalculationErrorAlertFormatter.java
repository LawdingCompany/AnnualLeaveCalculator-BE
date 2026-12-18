package com.lawding.global.alert;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * 계산 시스템 오류 알림을 Discord 메시지(한국어) 문자열로 만듭니다.
 * <p>
 * Discord {@code content} 최대 길이는 2000자이므로, 넘치면 뒤를 잘라 2000자 이내로 맞춥니다.
 */
public final class CalculationErrorAlertFormatter {

    /** Discord content 최대 길이 */
    public static final int MAX_CONTENT_LENGTH = 2000;

    private static final String TRUNCATION_SUFFIX = "...";
    private static final int MAX_EXCEPTION_MESSAGE_LENGTH = 500;
    private static final int MAX_FRAME_LENGTH = 300;
    private static final String DASH = "-";

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final DateTimeFormatter TIME_FORMAT =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    private CalculationErrorAlertFormatter() {
    }

    public static String format(CalculationErrorAlert alert) {
        StringBuilder sb = new StringBuilder();
        sb.append("🚨 **[LawDing] 연차 계산 시스템 오류**\n");
        sb.append("- 시각: ").append(formatTime(alert.occurredAt())).append(" KST\n");
        sb.append("- requestId: ").append(valueOrDash(alert.requestId())).append('\n');
        sb.append("- platform: ").append(valueOrDash(alert.platform())).append('\n');
        sb.append("- 요청: calculationType=").append(valueOrDash(alert.calculationType()))
            .append(", hireDate=").append(valueOrDash(alert.hireDate()))
            .append(", referenceDate=").append(valueOrDash(alert.referenceDate()))
            .append(", fiscalYear=").append(valueOrDash(alert.fiscalYear()))
            .append('\n');
        sb.append("- 예외: ").append(formatException(alert)).append('\n');
        sb.append("- 최상단 프레임: ").append(truncate(valueOrDash(alert.topFrame()), MAX_FRAME_LENGTH))
            .append('\n');
        sb.append("- elapsedMs: ").append(alert.elapsedMs()).append("ms");

        return truncate(sb.toString(), MAX_CONTENT_LENGTH);
    }

    private static String formatTime(java.time.Instant occurredAt) {
        if (occurredAt == null) {
            return DASH;
        }
        return occurredAt.atZone(KST).format(TIME_FORMAT);
    }

    private static String formatException(CalculationErrorAlert alert) {
        String className = valueOrDash(alert.exceptionClass());
        String message = alert.exceptionMessage();
        if (message == null || message.isBlank()) {
            return className;
        }
        String oneLine = message.replaceAll("\\s+", " ").trim();
        return className + ": " + truncate(oneLine, MAX_EXCEPTION_MESSAGE_LENGTH);
    }

    private static String valueOrDash(Object value) {
        if (value == null) {
            return DASH;
        }
        String text = String.valueOf(value);
        return text.isBlank() ? DASH : text;
    }

    /**
     * 문자열을 {@code maxLength} 이내로 자릅니다. 잘릴 때는 끝에 "..." 를 붙이고,
     * 서로게이트 쌍(이모지 등)의 중간은 자르지 않습니다.
     */
    static String truncate(String text, int maxLength) {
        if (text == null || text.length() <= maxLength) {
            return text;
        }
        int end = maxLength - TRUNCATION_SUFFIX.length();
        if (end > 0 && Character.isHighSurrogate(text.charAt(end - 1))) {
            end--;
        }
        return text.substring(0, end) + TRUNCATION_SUFFIX;
    }
}
