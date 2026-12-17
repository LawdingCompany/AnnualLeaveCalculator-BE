package com.lawding.annualleave.calculator;

import static com.lawding.annualleave.support.AnnualLeaveConstants.BASE_ANNUAL_LEAVE;

import com.lawding.annualleave.domain.flow.context.ProratedContext;
import com.lawding.annualleave.domain.flow.detail.CalculationDetail;
import com.lawding.annualleave.domain.flow.detail.ProratedDetail;
import com.lawding.annualleave.dto.response.AttendanceRateResponse;
import com.lawding.annualleave.dto.response.PrescribeWorkingRatioResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;

public class ProratedCalculator implements LeaveCalculator<ProratedContext> {

    @Override
    public CalculationDetail calculate(ProratedContext context) {
        BigDecimal prescribeWorkingRatio = context.getPrescribedWorkingRatioForProrated();
        BigDecimal base = BigDecimal.valueOf(BASE_ANNUAL_LEAVE);
        BigDecimal proratedLeaveDays = base.multiply(prescribeWorkingRatio);
        double totalLeaveDays = proratedLeaveDays.setScale(2, RoundingMode.UP).doubleValue();
        return ProratedDetail.builder()
            .accrualPeriod(context.getAccrualPeriod())
            .availablePeriod(context.getAvailablePeriod())
            .attendanceRate(AttendanceRateResponse.from(context.getAttendanceRate()))
            .prescribedWorkingRatio(
                PrescribeWorkingRatioResponse.from(context.getPrescribedWorkingRatio()))
            .prescribedWorkingRatioForProrated(
                prescribeWorkingRatio.setScale(2, RoundingMode.DOWN).doubleValue())
            .serviceYears(context.getServiceYears())
            .totalLeaveDays(totalLeaveDays)
            .build();
    }
}