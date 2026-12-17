package com.lawding.annualleave.support;

import static org.assertj.core.api.Assertions.assertThat;

import com.lawding.annualleave.domain.DatePeriod;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("연차 계산 보조 유틸 함수 단위 테스트")
public class AnnualLeaveHelperTest {

    @Nested
    @DisplayName("가산 연차 계산 테스트")
    class AdditionalLeaveTest {
        @Test
        @DisplayName("근속연수별 가산 연차 규칙 검증 (1년:0, 3년:1, 25년:10)")
        void calculateAdditionalLeave() {
            assertThat(AnnualLeaveHelper.calculateAdditionalLeave(1)).isEqualTo(0);
            assertThat(AnnualLeaveHelper.calculateAdditionalLeave(3)).isEqualTo(1);
            assertThat(AnnualLeaveHelper.calculateAdditionalLeave(25)).isEqualTo(10); // MAX 캡 확인
        }
    }

    @Nested
    @DisplayName("출근율(AR) 계산 테스트")
    class AttendanceRateTest {
        @Test
        @DisplayName("결근일과 소정근로제외일이 중복될 경우, 결근에서 제외하고 계산해야 함")
        void calculateAttendanceRate_overlap() {
            // Given
            int prescribedDays = 20;
            Set<LocalDate> absentDays = Set.of(
                LocalDate.of(2024, 1, 2), // 결근 1
                LocalDate.of(2024, 1, 3)  // 결근 2 (하지만 제외일과 겹침)
            );
            Set<LocalDate> excludedDays = Set.of(
                LocalDate.of(2024, 1, 3)  // 소정근로 제외일
            );

            // When
            var result = AnnualLeaveHelper.calculateAttendanceRate(prescribedDays, absentDays, excludedDays);

            // Then
            // 분모: 20 - 1 = 19
            // 분자: 20 - 1(제외) - 1(순수결근) = 18
            assertThat(result.numerator()).isEqualTo(18);
            assertThat(result.denominator()).isEqualTo(19);
        }
    }

    @Nested
    @DisplayName("근무일 추출 테스트")
    class WorkingDaysTest {
        @Test
        @DisplayName("산정 기간 내의 결근 기간 중 주말과 공휴일은 제외하고 평일만 추출해야 함")
        void getWorkingDaysInPeriods() {
            // Given
            DatePeriod accrualPeriod = new DatePeriod(
                LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 31)
            );
            List<DatePeriod> absentPeriods = List.of(
                new DatePeriod(LocalDate.of(2024, 1, 5), LocalDate.of(2024, 1, 10))
                // 5(금), 6(토), 7(일), 8(월), 9(화), 10(수) -> 토,일 제외 평일은 4일
            );
            Set<LocalDate> holidays = Set.of(LocalDate.of(2024, 1, 1)); // 신정

            // When
            Set<LocalDate> result = AnnualLeaveHelper.getWorkingDaysInPeriods(accrualPeriod, absentPeriods, holidays);

            // Then
            assertThat(result).hasSize(4);
            assertThat(result).containsExactlyInAnyOrder(
                LocalDate.of(2024, 1, 5),
                LocalDate.of(2024, 1, 8),
                LocalDate.of(2024, 1, 9),
                LocalDate.of(2024, 1, 10)
            );
        }
    }

}
