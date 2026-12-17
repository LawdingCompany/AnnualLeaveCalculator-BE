package com.lawding.annualleave.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.lawding.annualleave.dto.AnnualLeaveResult;
import com.lawding.annualleave.dto.request.AnnualLeaveRequest;
import com.lawding.annualleave.dto.response.AnnualLeaveResponse;
import com.lawding.annualleave.service.AnnualLeaveCalculationService;
import com.lawding.global.filter.ApiRequestLoggingFilter;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 연차 계산 API — Lambda {@code AnnualLeaveCalculatorLambdaHandler}의 HTTP 계약을 그대로 옮긴 컨트롤러.
 * <p>
 * 패리티 유지 포인트(Lambda와 동일):
 * <ul>
 *     <li>성공: 200 + {@code application/json} + {@link AnnualLeaveResponse} 직렬화 본문</li>
 *     <li>실패: <b>400 + 평문 {@code e.getMessage()}</b> (에러코드 필드 없음, Content-Type 없음에 준함)</li>
 *     <li>{@code calculationId} = 요청 추적 ID (Lambda는 AWS requestId, BE는 {@code ApiRequestLoggingFilter}의 traceId)</li>
 *     <li>요청 본문 파싱은 Lambda와 같은 설정의 전용 ObjectMapper(JavaTimeModule + 날짜를 타임스탬프로 쓰지 않음)로 수행</li>
 * </ul>
 * 헤더 검증({@code X-Platform} 필수/값 검사)은 BE의 {@code PlatformHeaderFilter}가 이미 수행하므로 컨트롤러에서 중복 검사하지 않습니다.
 * 예외를 컨트롤러 안에서 모두 처리해 {@code @RestControllerAdvice}(JSON 에러 응답)를 타지 않게 합니다.
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/annual-leaves")
public class AnnualLeaveCalculationController {

    /** Lambda 핸들러와 동일 설정의 전용 매퍼 (Spring 기본 매퍼의 미지 필드 허용과 다르게 동작) */
    private static final ObjectMapper MAPPER = new ObjectMapper()
        .registerModule(new JavaTimeModule())
        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private static final DateTimeFormatter SUMMARY_TIME_FORMAT =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    private final AnnualLeaveCalculationService annualLeaveCalculationService;

    @PostMapping(value = "/calculate", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> calculate(
        @RequestHeader(value = "X-Platform", required = false) String platform,
        @RequestHeader(value = "X-Test", required = false) String testMode,
        @RequestBody(required = false) String body
    ) {
        String calculationId = calculationId();
        long startTime = System.currentTimeMillis();

        try {
            AnnualLeaveRequest request = MAPPER.readValue(body, AnnualLeaveRequest.class);
            AnnualLeaveResult result = annualLeaveCalculationService.calculate(request);
            String responseBody = MAPPER.writeValueAsString(
                AnnualLeaveResponse.of(result, calculationId));

            log.info(
                "[summary] timestamp={}, executionTime={}ms, platform={}, testMode={}, requestId={} context={} result={}",
                ZonedDateTime.now(ZoneId.of("Asia/Seoul")).format(SUMMARY_TIME_FORMAT),
                System.currentTimeMillis() - startTime,
                platform,
                testMode,
                calculationId,
                body,
                responseBody);

            return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(responseBody);

        } catch (Exception e) {
            // Lambda와 동일: 모든 예외를 400 + 평문 메시지로 반환
            log.error("[annual-leave] 계산 실패: {}, requestId={}, 오류 발생 지점: {}",
                e.getMessage(), calculationId, findErrorOrigin(e), e);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    /**
     * Lambda의 {@code context.getAwsRequestId()} 자리 — BE에서는 요청 로깅 필터가 만든 traceId를 사용합니다.
     */
    private String calculationId() {
        String traceId = MDC.get(ApiRequestLoggingFilter.TRACE_ID);
        return (traceId != null && !traceId.isBlank()) ? traceId : UUID.randomUUID().toString();
    }

    private String findErrorOrigin(Exception e) {
        if (e.getStackTrace().length > 0) {
            var el = e.getStackTrace()[0];
            return el.getClassName() + ":" + el.getLineNumber();
        }
        return "unknown";
    }
}
