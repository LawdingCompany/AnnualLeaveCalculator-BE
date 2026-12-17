package com.lawding.calculationlog.dto;

import com.lawding.calculationlog.entity.CalculationLogStatus;
import java.time.LocalDate;

/**
 * 관리자 계산 내역 조회 조건. {@code null} 인 항목은 필터하지 않습니다.
 */
public record CalculationLogSearchCondition(
    CalculationLogStatus status,
    Integer calculationType,
    String platform,
    LocalDate startDate,
    LocalDate endDate
) {

}
