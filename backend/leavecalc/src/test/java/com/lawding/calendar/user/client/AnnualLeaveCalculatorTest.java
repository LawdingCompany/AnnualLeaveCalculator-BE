package com.lawding.calendar.user.client;

import static org.assertj.core.api.Assertions.assertThat;

import com.lawding.annualleave.holiday.HolidayCalendarStub;
import com.lawding.annualleave.service.AnnualLeaveCalculationService;
import com.lawding.annualleave.strategy.factory.CalculationStrategyFactory;
import com.lawding.calendar.user.client.dto.AnnualLeaveCalculationDetail;
import com.lawding.calendar.user.client.dto.AnnualLeaveCalculationResponse;
import com.lawding.calendar.user.enums.LeaveAccrualBasis;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 연차 이월 배치가 쓰는 어댑터 검증.
 * <p>
 * 예전에는 HTTP(api.lawding.net)로 Lambda를 불렀고, 이제는 내부 서비스를 직접 부릅니다.
 * {@code LeaveBalanceRolloverService}가 기대하는 형태(=기존 응답 DTO)로 정확히 변환되는지 확인합니다.
 */
class AnnualLeaveCalculatorTest {

    private final AnnualLeaveCalculator calculator = new AnnualLeaveCalculator(
        new AnnualLeaveCalculationService(
            new CalculationStrategyFactory(HolidayCalendarStub.of2024())));

    @Test
    @DisplayName("입사일 방식: 연차 15일과 사용기간이 기존 응답 DTO로 매핑된다")
    void hireDateBasisMapsToLegacyResponse() {
        AnnualLeaveCalculationResponse response = calculator.calculate(
            LeaveAccrualBasis.HIRE_DATE,
            LocalDate.of(2024, 1, 1),
            null,
            LocalDate.of(2025, 1, 1));

        assertThat(response.leaveType()).isEqualTo("ANNUAL");
        assertThat(response.calculationType()).isEqualTo("HIRE_DATE");
        assertThat(response.fiscalYear()).isNull();
        assertThat(response.hireDate()).isEqualTo("2024-01-01");
        assertThat(response.referenceDate()).isEqualTo("2025-01-01");

        // 롤오버의 source_key({uuid})로 쓸 수 있어야 합니다
        assertThat(UUID.fromString(response.calculationId())).isNotNull();

        AnnualLeaveCalculationDetail detail = response.calculationDetail();
        assertThat(detail).isNotNull();
        assertThat(detail.totalLeaveDays()).isEqualByComparingTo(BigDecimal.valueOf(15.0));
        assertThat(detail.availablePeriod().startDate()).isEqualTo(LocalDate.of(2025, 1, 1));
        assertThat(detail.availablePeriod().endDate()).isEqualTo(LocalDate.of(2025, 12, 31));
        assertThat(detail.monthlyDetail()).isNull();
        assertThat(detail.proratedDetail()).isNull();
    }

    @Test
    @DisplayName("회계연도 방식: fiscalYear(MM-01) 생성과 월차+비례 하위 상세가 모두 매핑된다")
    void fiscalYearBasisMapsNestedDetail() {
        AnnualLeaveCalculationResponse response = calculator.calculate(
            LeaveAccrualBasis.FISCAL_YEAR,
            LocalDate.of(2024, 7, 1),
            3,
            LocalDate.of(2025, 3, 1));

        assertThat(response.leaveType()).isEqualTo("MONTHLY_AND_PRORATED");
        assertThat(response.fiscalYear()).isEqualTo("03-01");

        AnnualLeaveCalculationDetail detail = response.calculationDetail();
        assertThat(detail.monthlyDetail()).isNotNull();
        assertThat(detail.monthlyDetail().availablePeriod()).isNotNull();
        assertThat(detail.proratedDetail()).isNotNull();
        assertThat(detail.proratedDetail().availablePeriod()).isNotNull();

        // 월차 + 비례 = 합계 (롤오버가 두 건의 grant로 나눠 저장하는 값)
        assertThat(detail.monthlyDetail().totalLeaveDays()
            .add(detail.proratedDetail().totalLeaveDays()))
            .isEqualByComparingTo(detail.totalLeaveDays());
    }
}
