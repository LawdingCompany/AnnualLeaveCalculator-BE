package com.lawding.calculationlog.entity;

/**
 * 계산 내역의 처리 결과.
 * <p>
 * 저장 실패가 계산 API 응답을 깨뜨리지 않도록, 저장은
 * {@code CalculationLogService#record} 에서 try-catch 로 격리합니다.
 */
public enum CalculationLogStatus {
    SUCCESS,
    FAIL;

    /**
     * 쿼리 파라미터 문자열을 상태로 변환합니다. 값이 없으면 null(필터 없음),
     * 값이 잘못되면 400(IllegalArgumentException → INVALID_INPUT)으로 응답합니다.
     */
    public static CalculationLogStatus from(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return CalculationLogStatus.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                "status는 SUCCESS 또는 FAIL 중 하나여야 합니다: " + value);
        }
    }
}
