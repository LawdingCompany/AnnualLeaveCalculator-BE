package com.lawding.annualleave.flow;

import com.lawding.annualleave.domain.AnnualLeaveContext;
import com.lawding.annualleave.domain.flow.FlowResult;
import java.time.LocalDate;

public interface CalculationFlow {
    // 계산 흐름
    public FlowResult process(AnnualLeaveContext context);

    // 근속 연차 계산
    public int calculateServiceYears(LocalDate startDate, LocalDate endDate);
}

