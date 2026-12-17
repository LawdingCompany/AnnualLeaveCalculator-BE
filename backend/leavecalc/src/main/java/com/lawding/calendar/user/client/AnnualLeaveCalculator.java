package com.lawding.calendar.user.client;

import com.lawding.annualleave.domain.DatePeriod;
import com.lawding.annualleave.domain.flow.detail.CalculationDetail;
import com.lawding.annualleave.domain.flow.detail.MonthlyAndProratedDetail;
import com.lawding.annualleave.dto.AnnualLeaveResult;
import com.lawding.annualleave.dto.request.AnnualLeaveRequest;
import com.lawding.annualleave.service.AnnualLeaveCalculationService;
import com.lawding.calendar.user.client.dto.AnnualLeaveCalculationDetail;
import com.lawding.calendar.user.client.dto.AnnualLeaveCalculationResponse;
import com.lawding.calendar.user.client.dto.LambdaDatePeriod;
import com.lawding.calendar.user.enums.LeaveAccrualBasis;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 연차 이월 배치용 계산 어댑터.
 * <p>
 * 이전에는 {@code POST https://api.lawding.net/annual-leaves/calculate}를 HTTP로 호출했지만,
 * Lambda 계산 엔진이 BE 안으로 들어왔으므로 <b>같은 애플리케이션의
 * {@link AnnualLeaveCalculationService}를 직접 호출</b>합니다.
 * (자기 자신을 HTTP로 부르면 nginx가 주입하는 {@code X-Internal-Auth}가 없어 403이 되거나,
 * Route 53 전환 전에는 AWS 경로로 나가 실패합니다.)
 * <p>
 * 반환 타입과 메서드 시그니처는 기존과 동일하게 유지해 {@code LeaveBalanceRolloverService}의 로직은 바뀌지 않습니다.
 * {@code calculationId}는 요청마다 새 UUID이며, 롤오버의 {@code leave_grants.source_key}
 * ({@code {uuid}:MONTHLY} / {@code {uuid}:PRORATED}) 형식도 그대로 유효합니다.
 */
@Component
@RequiredArgsConstructor
public class AnnualLeaveCalculator {

    private final AnnualLeaveCalculationService annualLeaveCalculationService;

    public AnnualLeaveCalculationResponse calculate(
        LeaveAccrualBasis basis,
        LocalDate hireDate,
        Integer fiscalYearBaseMonth,
        LocalDate referenceDate
    ) {
        String fiscalYear = basis == LeaveAccrualBasis.FISCAL_YEAR
            ? String.format("%02d-01", fiscalYearBaseMonth)
            : null;

        AnnualLeaveRequest request = AnnualLeaveRequest.builder()
            .calculationType(basis.getCode())
            .fiscalYear(fiscalYear)
            .hireDate(hireDate.toString())
            .referenceDate(referenceDate.toString())
            .build();

        AnnualLeaveResult result = annualLeaveCalculationService.calculate(request);

        return new AnnualLeaveCalculationResponse(
            java.util.UUID.randomUUID().toString(),
            result.calculationType(),
            result.fiscalYear(),
            result.hireDate(),
            result.referenceDate(),
            result.leaveType(),
            toCalculationDetail(result.calculationDetail())
        );
    }

    private AnnualLeaveCalculationDetail toCalculationDetail(CalculationDetail detail) {
        if (detail == null) {
            return null;
        }
        if (detail instanceof MonthlyAndProratedDetail monthlyAndProrated) {
            return new AnnualLeaveCalculationDetail(
                toLambdaDatePeriod(detail.getAccrualPeriod()),
                toLambdaDatePeriod(detail.getAvailablePeriod()),
                BigDecimal.valueOf(detail.getTotalLeaveDays()),
                toCalculationDetail(monthlyAndProrated.getMonthlyDetail()),
                toCalculationDetail(monthlyAndProrated.getProratedDetail())
            );
        }
        return new AnnualLeaveCalculationDetail(
            toLambdaDatePeriod(detail.getAccrualPeriod()),
            toLambdaDatePeriod(detail.getAvailablePeriod()),
            BigDecimal.valueOf(detail.getTotalLeaveDays()),
            null,
            null
        );
    }

    private LambdaDatePeriod toLambdaDatePeriod(DatePeriod period) {
        if (period == null) {
            return null;
        }
        return new LambdaDatePeriod(period.startDate(), period.endDate());
    }
}
