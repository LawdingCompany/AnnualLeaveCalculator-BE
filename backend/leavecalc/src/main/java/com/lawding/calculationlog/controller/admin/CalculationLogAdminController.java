package com.lawding.calculationlog.controller.admin;

import com.lawding.calculationlog.dto.CalculationLogSearchCondition;
import com.lawding.calculationlog.dto.response.admin.CalculationLogAdminResponse;
import com.lawding.calculationlog.entity.CalculationLog;
import com.lawding.calculationlog.entity.CalculationLogStatus;
import com.lawding.calculationlog.service.CalculationLogService;
import com.lawding.global.common.dto.response.ApiResponse;
import com.lawding.global.common.dto.response.PageResponse;
import com.lawding.global.common.enums.Platform;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 관리자 계산 내역 조회 API.
 * <p>
 * 컨벤션은 기존 {@code /admin/*} 컨트롤러와 동일합니다: {@code ApiResponse<PageResponse<...>>},
 * {@code page} 는 0부터 시작.
 */
@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/calculation-logs")
public class CalculationLogAdminController {

    private final CalculationLogService calculationLogService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<CalculationLogAdminResponse>>> getCalculationLogs(
        @RequestParam(defaultValue = "0") @Min(0) int page,
        @RequestParam(defaultValue = "20") @Min(1) @Max(200) int size,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) Integer calculationType,
        @RequestParam(required = false) String platform,
        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        CalculationLogSearchCondition condition = new CalculationLogSearchCondition(
            CalculationLogStatus.from(status),
            calculationType,
            validatedPlatform(platform),
            startDate,
            endDate
        );

        Page<CalculationLog> result = calculationLogService.search(
            condition, CalculationLogService.latestFirst(page, size));

        log.info("계산 내역 조회: page={}, size={}, status={}, calculationType={}, platform={}, "
                + "startDate={}, endDate={}, totalElements={}",
            page, size, condition.status(), calculationType, condition.platform(),
            startDate, endDate, result.getTotalElements());

        return ResponseEntity.ok(
            ApiResponse.ok(
                PageResponse.from(result.map(CalculationLogAdminResponse::from))
            )
        );
    }

    private String validatedPlatform(String platform) {
        if (platform == null || platform.isBlank()) {
            return null;
        }
        if (!Platform.supports(platform)) {
            throw new IllegalArgumentException(
                "platform은 web, ios, android 중 하나여야 합니다: " + platform);
        }
        return platform.trim().toLowerCase();
    }
}
