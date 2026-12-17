package com.lawding.annualleave.calculator;

import com.lawding.annualleave.domain.flow.context.CalculationContext;
import com.lawding.annualleave.domain.flow.context.MonthlyAndProratedContext;
import com.lawding.annualleave.domain.flow.context.MonthlyContext;
import com.lawding.annualleave.domain.flow.context.ProratedContext;
import com.lawding.annualleave.domain.flow.detail.CalculationDetail;
import com.lawding.annualleave.domain.flow.detail.MonthlyAndProratedDetail;
import com.lawding.annualleave.domain.flow.detail.MonthlyDetail;
import com.lawding.annualleave.exception.AnnualLeaveException;
import com.lawding.annualleave.exception.AnnualLeaveErrorCode;
import java.math.BigDecimal;
import java.math.RoundingMode;

public class MonthlyAndProratedCalculator implements LeaveCalculator<MonthlyAndProratedContext> {

    private final MonthlyCalculator monthlyCalc;
    private final ProratedCalculator proratedCalc;

    public MonthlyAndProratedCalculator(MonthlyCalculator monthlyCalc,
        ProratedCalculator proratedCalc) {
        this.monthlyCalc = monthlyCalc;
        this.proratedCalc = proratedCalc;
    }

    @Override
    public CalculationDetail calculate(MonthlyAndProratedContext context) {
        MonthlyContext monthlyContext = context.getMonthlyContext();
        MonthlyDetail monthlyDetail = (MonthlyDetail) monthlyCalc.calculate(monthlyContext);

        CalculationContext proratedContext = context.getProratedContext();
        CalculationDetail proratedDetail;
        if (proratedContext instanceof MonthlyContext mCtx) {
            proratedDetail = monthlyCalc.calculate(mCtx);
        } else if (proratedContext instanceof ProratedContext pCtx) {
            proratedDetail = proratedCalc.calculate(pCtx);
        } else {
            throw new AnnualLeaveException(AnnualLeaveErrorCode.PRORATED_TYPE_ERROR);
        }
        double totalLeaveDays = BigDecimal.valueOf(monthlyDetail.getTotalLeaveDays())
            .add(BigDecimal.valueOf(proratedDetail.getTotalLeaveDays()))
            .setScale(2, RoundingMode.UP)
            .doubleValue();

        return MonthlyAndProratedDetail
            .builder()
            .totalLeaveDays(totalLeaveDays)
            .monthlyDetail(monthlyDetail)
            .proratedDetail(proratedDetail)
            .build();
    }
}
