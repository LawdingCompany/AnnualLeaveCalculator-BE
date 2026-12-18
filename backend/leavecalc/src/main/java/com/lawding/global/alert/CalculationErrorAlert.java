package com.lawding.global.alert;

import java.time.Instant;

/**
 * 연차 계산 시스템 오류 알림 메시지를 만들기 위한 값.
 *
 * @param occurredAt       오류가 난 시각 (Instant, 표시할 때 KST 로 변환)
 * @param requestId        요청 추적 ID (MDC traceId 또는 UUID)
 * @param platform         X-Platform 헤더 값
 * @param calculationType  요청의 calculationType (파싱 실패 시 null)
 * @param hireDate         요청의 hireDate
 * @param referenceDate    요청의 referenceDate
 * @param fiscalYear       요청의 fiscalYear
 * @param exceptionClass   예외 클래스 전체 이름
 * @param exceptionMessage 예외 메시지
 * @param topFrame         최상단 스택 프레임 ("클래스.메서드(파일:라인)")
 * @param elapsedMs        요청 처리 경과 시간(ms)
 */
public record CalculationErrorAlert(
    Instant occurredAt,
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
}
