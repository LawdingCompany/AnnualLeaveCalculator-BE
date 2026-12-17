package com.lawding.calculationlog.dto.response.admin;

import com.lawding.calculationlog.entity.CalculationLog;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 관리자 계산 내역 목록/상세 응답.
 */
public record CalculationLogAdminResponse(
    Long id,
    String calculationId,
    String platform,
    Integer calculationType,
    String hireDate,
    String referenceDate,
    String fiscalYear,
    BigDecimal totalLeaveDays,
    String status,
    String errorMessage,
    String requestJson,
    String responseJson,
    Long elapsedMs,
    LocalDateTime createdAt
) {

    public static CalculationLogAdminResponse from(CalculationLog log) {
        return new CalculationLogAdminResponse(
            log.getId(),
            log.getCalculationId(),
            log.getPlatform(),
            log.getCalculationType(),
            log.getHireDate(),
            log.getReferenceDate(),
            log.getFiscalYear(),
            log.getTotalLeaveDays(),
            log.getStatus() == null ? null : log.getStatus().name(),
            log.getErrorMessage(),
            log.getRequestJson(),
            log.getResponseJson(),
            log.getElapsedMs(),
            log.getCreatedAt()
        );
    }
}
