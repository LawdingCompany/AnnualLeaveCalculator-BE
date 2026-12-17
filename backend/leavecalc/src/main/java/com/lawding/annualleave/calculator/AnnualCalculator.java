package com.lawding.annualleave.calculator;

import static com.lawding.annualleave.support.AnnualLeaveConstants.BASE_ANNUAL_LEAVE;
import static com.lawding.annualleave.support.AnnualLeaveHelper.*;

import com.lawding.annualleave.domain.flow.context.AnnualContext;
import com.lawding.annualleave.domain.flow.detail.AnnualDetail;
import com.lawding.annualleave.domain.flow.detail.CalculationDetail;
import com.lawding.annualleave.dto.response.AttendanceRateResponse;
import com.lawding.annualleave.dto.response.PrescribeWorkingRatioResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;

public class AnnualCalculator implements LeaveCalculator<AnnualContext> {

    @Override
    public CalculationDetail calculate(AnnualContext context) {
        int additionalLeave = calculateAdditionalLeave(context.getServiceYears());
        BigDecimal base = BigDecimal.valueOf(BASE_ANNUAL_LEAVE + additionalLeave);
        BigDecimal result;
        if (context.getPrescribedWorkingRatio().isUnderMinimumPWRRatio()) {
            result = base.multiply(context.getPrescribedWorkingRatio().rate());
        } else {
            result = base;
        }
        double totalLeaveDays = result.setScale(2, RoundingMode.UP).doubleValue();
        return AnnualDetail.builder()
            .accrualPeriod(context.getAccrualPeriod())
            .availablePeriod(context.getAvailablePeriod())
            .attendanceRate(AttendanceRateResponse.from(context.getAttendanceRate()))
            .prescribedWorkingRatio(
                PrescribeWorkingRatioResponse.from(context.getPrescribedWorkingRatio()))
            .serviceYears(context.getServiceYears())
            .additionalLeave(additionalLeave)
            .totalLeaveDays(totalLeaveDays)
            .build();
    }
}