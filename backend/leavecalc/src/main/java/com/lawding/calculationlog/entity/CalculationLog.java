package com.lawding.calculationlog.entity;

import com.lawding.calculationlog.dto.CalculationLogRecord;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 연차 계산 내역 (2호기 PostgreSQL {@code calculation_logs}).
 * <p>
 * 웹/앱이 호출한 {@code POST /annual-leaves/calculate} 요청 1건당 1행을 남깁니다.
 * 새벽 이월 배치처럼 서버 내부에서 {@code AnnualLeaveCalculationService} 를 직접 호출하는 경로는
 * 컨트롤러를 지나지 않으므로 여기에 기록되지 않습니다.
 * <p>
 * DDL 은 {@code ddl-auto: validate} 이므로 테이블을 먼저 만들어야 합니다.
 * 스키마: {@code oci/deploy/db/calculation_logs.sql}
 */
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Entity
@Table(name = "calculation_logs")
public class CalculationLog {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final int ERROR_MESSAGE_MAX_LENGTH = 1000;
    private static final int JSON_MAX_LENGTH = 20000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    /** 요청 추적 ID (ApiRequestLoggingFilter 의 traceId) */
    @Column(name = "calculation_id", length = 64, nullable = false)
    private String calculationId;

    /** 요청 플랫폼 (web / ios / android, X-Platform 헤더) */
    @Column(name = "platform", length = 20)
    private String platform;

    /** 산정 방식 코드 (1=입사일, 2=회계연도) */
    @Column(name = "calculation_type")
    private Integer calculationType;

    @Column(name = "hire_date", length = 20)
    private String hireDate;

    @Column(name = "reference_date", length = 20)
    private String referenceDate;

    @Column(name = "fiscal_year", length = 20)
    private String fiscalYear;

    /** 계산 결과 총 연차일수 */
    @Column(name = "total_leave_days", precision = 10, scale = 2)
    private BigDecimal totalLeaveDays;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    private CalculationLogStatus status;

    @Column(name = "error_message", length = ERROR_MESSAGE_MAX_LENGTH)
    private String errorMessage;

    /** 요청 본문 (원문 JSON) */
    @Column(name = "request_json", length = JSON_MAX_LENGTH)
    private String requestJson;

    /** 응답 본문 (성공 시 원문 JSON) */
    @Column(name = "response_json", length = JSON_MAX_LENGTH)
    private String responseJson;

    /** 계산 소요 시간(ms) */
    @Column(name = "elapsed_ms", nullable = false)
    private Long elapsedMs;

    /** 기록 시각 (KST, timestamp without time zone) */
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public static CalculationLog success(CalculationLogRecord record) {
        return of(record, CalculationLogStatus.SUCCESS, null);
    }

    public static CalculationLog failure(CalculationLogRecord record, String errorMessage) {
        return of(record, CalculationLogStatus.FAIL, errorMessage);
    }

    private static CalculationLog of(CalculationLogRecord record, CalculationLogStatus status,
        String errorMessage) {
        return CalculationLog.builder()
            .calculationId(record.calculationId())
            .platform(record.platform())
            .calculationType(record.calculationType())
            .hireDate(truncate(record.hireDate(), 20))
            .referenceDate(truncate(record.referenceDate(), 20))
            .fiscalYear(truncate(record.fiscalYear(), 20))
            .totalLeaveDays(record.totalLeaveDays())
            .status(status)
            .errorMessage(truncate(errorMessage, ERROR_MESSAGE_MAX_LENGTH))
            .requestJson(truncate(record.requestJson(), JSON_MAX_LENGTH))
            .responseJson(truncate(record.responseJson(), JSON_MAX_LENGTH))
            .elapsedMs(record.elapsedMs())
            .createdAt(LocalDateTime.now(KST))
            .build();
    }

    private static String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
