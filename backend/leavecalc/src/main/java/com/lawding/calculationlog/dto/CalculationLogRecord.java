package com.lawding.calculationlog.dto;

import java.math.BigDecimal;

/**
 * 계산 내역 저장 값 (상태·에러 메시지를 제외한 순수 데이터).
 * <p>
 * 성공/실패 표시는 {@code CalculationLog.success(...)} / {@code CalculationLog.failure(...)} 가 붙입니다.
 */
public record CalculationLogRecord(
    String calculationId,
    String platform,
    Integer calculationType,
    String hireDate,
    String referenceDate,
    String fiscalYear,
    BigDecimal totalLeaveDays,
    String requestJson,
    String responseJson,
    long elapsedMs
) {

}
