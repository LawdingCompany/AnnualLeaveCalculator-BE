package com.lawding.global.alert;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.lawding.annualleave.dto.request.AnnualLeaveRequest;
import com.lawding.annualleave.dto.request.NonWorkingPeriodDto;
import com.lawding.annualleave.exception.AnnualLeaveErrorCode;
import com.lawding.annualleave.exception.AnnualLeaveException;
import java.io.IOException;
import java.time.DateTimeException;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;

/**
 * 계산 오류 분류 규칙 문서화.
 * <p>
 * 사용자 기준: "500 제외하고 단순입력오류 제외하고 계산시스템적오류만 알려줘."
 * 단순 입력 오류는 알림 X, 그 외(애매한 경계 포함)는 시스템 오류로 보고 알림 O.
 */
class CalculationErrorClassifierTest {

    private static AnnualLeaveRequest validHireDateRequest() {
        return AnnualLeaveRequest.builder()
            .calculationType(1)
            .hireDate("2024-01-01")
            .referenceDate("2025-01-01")
            .build();
    }

    private static AnnualLeaveRequest validFiscalYearRequest() {
        return AnnualLeaveRequest.builder()
            .calculationType(2)
            .fiscalYear("01-01")
            .hireDate("2024-01-01")
            .referenceDate("2025-01-01")
            .build();
    }

    @Nested
    @DisplayName("단순 입력 오류 — 알림을 보내지 않는다")
    class InputErrors {

        @Test
        @DisplayName("산정방식 오류 AnnualLeaveException(INVALID_CALCULATION_TYPE)")
        void annualLeaveExceptionInvalidCalculationType() {
            Exception error = new AnnualLeaveException(AnnualLeaveErrorCode.INVALID_CALCULATION_TYPE);

            assertThat(CalculationErrorClassifier.isSystemError(error, validHireDateRequest())).isFalse();
        }

        @Test
        @DisplayName("비례연차 타입 오류 AnnualLeaveException(PRORATED_TYPE_ERROR)")
        void annualLeaveExceptionProratedTypeError() {
            Exception error = new AnnualLeaveException(AnnualLeaveErrorCode.PRORATED_TYPE_ERROR);

            assertThat(CalculationErrorClassifier.isSystemError(error, validHireDateRequest())).isFalse();
        }

        @Test
        @DisplayName("JSON 문법 오류 JsonParseException")
        void jsonParseException() {
            Exception error = new JsonParseException("Unexpected end-of-input");

            assertThat(CalculationErrorClassifier.isSystemError(error, null)).isFalse();
        }

        @Test
        @DisplayName("JSON 타입 불일치 InvalidFormatException (JsonMappingException 계열)")
        void jacksonDatabindInvalidFormatException() {
            Exception error = InvalidFormatException.from(null, "Cannot deserialize value of type int", "abc", Integer.class);

            assertThat(CalculationErrorClassifier.isSystemError(error, null)).isFalse();
        }

        @Test
        @DisplayName("날짜 형식 오류 DateTimeParseException")
        void dateTimeParseException() {
            Exception error = new DateTimeParseException("Text '2024-13-01' could not be parsed", "2024-13-01", 0);

            assertThat(CalculationErrorClassifier.isSystemError(error, validHireDateRequest())).isFalse();
        }

        @Test
        @DisplayName("날짜 범위 오류 등 DateTimeException")
        void dateTimeException() {
            Exception error = new DateTimeException("Invalid date");

            assertThat(CalculationErrorClassifier.isSystemError(error, validHireDateRequest())).isFalse();
        }

        @Test
        @DisplayName("IllegalArgumentException")
        void illegalArgumentException() {
            Exception error = new IllegalArgumentException("argument \"content\" is null");

            assertThat(CalculationErrorClassifier.isSystemError(error, validHireDateRequest())).isFalse();
        }

        @Test
        @DisplayName("NumberFormatException")
        void numberFormatException() {
            Exception error = new NumberFormatException("For input string: \"abc\"");

            assertThat(CalculationErrorClassifier.isSystemError(error, validHireDateRequest())).isFalse();
        }

        @Test
        @DisplayName("요청 본문이 null 이라 request 가 null 인 상태의 NPE")
        void npeWithNullRequest() {
            Exception error = new NullPointerException();

            assertThat(CalculationErrorClassifier.isSystemError(error, null)).isFalse();
        }

        @Test
        @DisplayName("hireDate 가 빠진 요청에서의 NPE")
        void npeWithMissingHireDate() {
            AnnualLeaveRequest request = AnnualLeaveRequest.builder()
                .calculationType(1)
                .referenceDate("2025-01-01")
                .build();
            Exception error = new NullPointerException();

            assertThat(CalculationErrorClassifier.isSystemError(error, request)).isFalse();
        }

        @Test
        @DisplayName("referenceDate 가 빠진 요청에서의 NPE")
        void npeWithMissingReferenceDate() {
            AnnualLeaveRequest request = AnnualLeaveRequest.builder()
                .calculationType(1)
                .hireDate("2024-01-01")
                .build();
            Exception error = new NullPointerException();

            assertThat(CalculationErrorClassifier.isSystemError(error, request)).isFalse();
        }

        @Test
        @DisplayName("회계연도 방식인데 fiscalYear 가 빠진 요청에서의 NPE")
        void npeWithMissingFiscalYear() {
            AnnualLeaveRequest request = AnnualLeaveRequest.builder()
                .calculationType(2)
                .hireDate("2024-01-01")
                .referenceDate("2025-01-01")
                .build();
            Exception error = new NullPointerException();

            assertThat(CalculationErrorClassifier.isSystemError(error, request)).isFalse();
        }

        @Test
        @DisplayName("비정상 근무기간의 날짜가 빠진 요청에서의 NPE")
        void npeWithMissingNonWorkingPeriodDate() {
            AnnualLeaveRequest request = AnnualLeaveRequest.builder()
                .calculationType(1)
                .hireDate("2024-01-01")
                .referenceDate("2025-01-01")
                .nonWorkingPeriods(List.of(NonWorkingPeriodDto.builder()
                    .type(2).startDate("2024-02-01").build()))
                .build();
            Exception error = new NullPointerException();

            assertThat(CalculationErrorClassifier.isSystemError(error, request)).isFalse();
        }

        @Test
        @DisplayName("회사 휴일 목록에 빈 값이 들어간 요청에서의 NPE")
        void npeWithNullCompanyHoliday() {
            AnnualLeaveRequest request = AnnualLeaveRequest.builder()
                .calculationType(1)
                .hireDate("2024-01-01")
                .referenceDate("2025-01-01")
                .companyHolidays(Arrays.asList("2024-05-06", null))
                .build();
            Exception error = new NullPointerException();

            assertThat(CalculationErrorClassifier.isSystemError(error, request)).isFalse();
        }

        @Test
        @DisplayName("입력 오류가 다른 예외의 cause 로 감싸진 경우")
        void inputErrorWrappedAsCause() {
            Exception error = new RuntimeException("wrapper",
                new DateTimeParseException("bad date", "2024-13-01", 0));

            assertThat(CalculationErrorClassifier.isSystemError(error, validHireDateRequest())).isFalse();
        }
    }

    @Nested
    @DisplayName("계산 시스템 오류 — Discord 알림을 보낸다")
    class SystemErrors {

        @Test
        @DisplayName("응답 검증 실패 IllegalStateException(\"Invalid annual leave calculation response\")")
        void invalidResponseIllegalStateException() {
            Exception error = new IllegalStateException("Invalid annual leave calculation response");

            assertThat(CalculationErrorClassifier.isSystemError(error, validHireDateRequest())).isTrue();
        }

        @Test
        @DisplayName("휴일 캐시 오류 등 IllegalStateException")
        void illegalStateException() {
            Exception error = new IllegalStateException("[annual-leave] 공휴일 캐시가 비어 있습니다.");

            assertThat(CalculationErrorClassifier.isSystemError(error, validHireDateRequest())).isTrue();
        }

        @Test
        @DisplayName("필수 입력이 모두 채워진 요청에서의 NPE 는 입력 오류로 볼 수 없다")
        void npeWithCompleteRequest() {
            Exception error = new NullPointerException("holidayCalendar");

            assertThat(CalculationErrorClassifier.isSystemError(error, validHireDateRequest())).isTrue();
            assertThat(CalculationErrorClassifier.isSystemError(error, validFiscalYearRequest())).isTrue();
        }

        @Test
        @DisplayName("DB 접근 오류 DataAccessException")
        void dataAccessException() {
            Exception error = new DataAccessResourceFailureException("database unavailable");

            assertThat(CalculationErrorClassifier.isSystemError(error, validHireDateRequest())).isTrue();
        }

        @Test
        @DisplayName("IndexOutOfBoundsException")
        void indexOutOfBoundsException() {
            Exception error = new IndexOutOfBoundsException("Index 5 out of bounds for length 3");

            assertThat(CalculationErrorClassifier.isSystemError(error, validHireDateRequest())).isTrue();
        }

        @Test
        @DisplayName("ArithmeticException")
        void arithmeticException() {
            Exception error = new ArithmeticException("/ by zero");

            assertThat(CalculationErrorClassifier.isSystemError(error, validHireDateRequest())).isTrue();
        }

        @Test
        @DisplayName("일반 RuntimeException")
        void genericRuntimeException() {
            Exception error = new RuntimeException("unexpected");

            assertThat(CalculationErrorClassifier.isSystemError(error, validHireDateRequest())).isTrue();
        }

        @Test
        @DisplayName("IOException (응답 직렬화 중 입출력 오류 등)")
        void ioException() {
            Exception error = new IOException("write failed");

            assertThat(CalculationErrorClassifier.isSystemError(error, validHireDateRequest())).isTrue();
        }

        @Test
        @DisplayName("서버 장애를 뜻하는 AnnualLeaveException 코드는 시스템 오류로 본다")
        void annualLeaveExceptionServerCodes() {
            assertThat(CalculationErrorClassifier.isSystemError(
                new AnnualLeaveException(AnnualLeaveErrorCode.DYNAMODB_CONNECT_FAILED),
                validHireDateRequest())).isTrue();
            assertThat(CalculationErrorClassifier.isSystemError(
                new AnnualLeaveException(AnnualLeaveErrorCode.INTERNAL_SERVER_ERROR),
                validHireDateRequest())).isTrue();
        }
    }
}
