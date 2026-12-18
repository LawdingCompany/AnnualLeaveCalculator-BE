package com.lawding.global.alert;

import com.fasterxml.jackson.core.JacksonException;
import com.lawding.annualleave.domain.CalculationType;
import com.lawding.annualleave.dto.request.AnnualLeaveRequest;
import com.lawding.annualleave.dto.request.NonWorkingPeriodDto;
import com.lawding.annualleave.exception.AnnualLeaveErrorCode;
import com.lawding.annualleave.exception.AnnualLeaveException;
import java.time.DateTimeException;
import java.util.List;

/**
 * {@code POST /annual-leaves/calculate} 의 catch 블록에 잡힌 예외를
 * "단순 입력 오류"와 "계산 시스템 오류"로 나눕니다.
 * <p>
 * 사용자가 정한 알림 기준(2026-12-18): "500 제외하고 단순입력오류 제외하고 계산시스템적오류만 알려줘."
 * <ul>
 *     <li>단순 입력 오류({@link #isSystemError} = false) — Discord 알림을 보내지 않습니다.</li>
 *     <li>계산 시스템 오류({@link #isSystemError} = true) — Discord 알림을 보냅니다.</li>
 * </ul>
 * 애매한 경계는 놓치는 것보다 알림이 오는 쪽이 낫다는 기준에 따라, 입력 오류로 명확히 설명되는 경우에만
 * 알림을 보내지 않고 나머지는 모두 시스템 오류로 봅니다.
 */
public final class CalculationErrorClassifier {

    /** 예외 원인 체인을 따라갈 때의 최대 깊이 (순환 참조 방어) */
    private static final int MAX_CAUSE_DEPTH = 16;

    private CalculationErrorClassifier() {
    }

    /**
     * @param error   컨트롤러 catch 에서 잡힌 예외
     * @param request 본문 파싱에 성공해 만들어진 요청 DTO (파싱 실패 시 null)
     * @return true 이면 계산 시스템 오류 → Discord 알림 대상
     */
    public static boolean isSystemError(Throwable error, AnnualLeaveRequest request) {
        if (error == null) {
            return false;
        }
        return !isInputError(error, request);
    }

    /**
     * 단순 입력 오류인지 판정합니다. 예외 자체뿐 아니라 cause 체인까지 확인합니다.
     */
    static boolean isInputError(Throwable error, AnnualLeaveRequest request) {
        Throwable current = error;
        int depth = 0;
        while (current != null && depth++ < MAX_CAUSE_DEPTH) {
            if (isInputErrorType(current, request)) {
                return true;
            }
            Throwable cause = current.getCause();
            if (cause == current) {
                break;
            }
            current = cause;
        }
        return false;
    }

    private static boolean isInputErrorType(Throwable error, AnnualLeaveRequest request) {
        // 산정방식 오류(INVALID_CALCULATION_TYPE), 비례연차 타입 오류(PRORATED_TYPE_ERROR) 등 사용자 입력 검증 예외.
        // 단, 서버 장애를 뜻하는 에러코드(DYNAMODB_CONNECT_FAILED, INTERNAL_SERVER_ERROR)는 시스템 오류로 봅니다.
        if (error instanceof AnnualLeaveException annualLeaveException) {
            AnnualLeaveErrorCode code = annualLeaveException.getErrorCode();
            return code != AnnualLeaveErrorCode.DYNAMODB_CONNECT_FAILED
                && code != AnnualLeaveErrorCode.INTERNAL_SERVER_ERROR;
        }
        // JSON 문법 오류·타입 불일치·알 수 없는 필드 등 본문 파싱 실패.
        // Jackson 2.15+ 에서는 JsonProcessingException 과 JsonMappingException(MismatchedInputException 포함)이
        // 서로 다른 형제 클래스라 공통 상위 타입인 JacksonException 으로 확인합니다.
        if (error instanceof JacksonException) {
            return true;
        }
        // "2024-13-01" 같은 날짜 형식/범위 오류 (DateTimeParseException 포함)
        if (error instanceof DateTimeException) {
            return true;
        }
        // NumberFormatException 포함. 잘못된 입력값으로 인한 인자 오류.
        if (error instanceof IllegalArgumentException) {
            return true;
        }
        // 필수 입력값이 빠진 상태에서의 NPE (예: null hireDate → LocalDate.parse(null))
        if (error instanceof NullPointerException) {
            return isMissingRequiredInput(request);
        }
        return false;
    }

    /**
     * 요청 DTO 에 필수 입력이 빠져 있는지 확인합니다.
     * <p>
     * 필수값이 모두 채워진 요청에서 난 NPE 는 입력 오류로 설명할 수 없으므로 시스템 오류(알림 대상)로 둡니다.
     */
    static boolean isMissingRequiredInput(AnnualLeaveRequest request) {
        if (request == null) {
            return true;
        }
        if (isBlank(request.getHireDate()) || isBlank(request.getReferenceDate())) {
            return true;
        }
        if (request.getCalculationType() == CalculationType.FISCAL_YEAR.getCode()
            && isBlank(request.getFiscalYear())) {
            return true;
        }
        List<NonWorkingPeriodDto> nonWorkingPeriods = request.getNonWorkingPeriods();
        if (nonWorkingPeriods != null) {
            for (NonWorkingPeriodDto period : nonWorkingPeriods) {
                if (period == null || isBlank(period.getStartDate()) || isBlank(period.getEndDate())) {
                    return true;
                }
            }
        }
        List<String> companyHolidays = request.getCompanyHolidays();
        if (companyHolidays != null) {
            for (String holiday : companyHolidays) {
                if (isBlank(holiday)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
