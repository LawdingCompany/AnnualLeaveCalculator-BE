package com.lawding.annualleave.calculator;

import com.lawding.annualleave.domain.flow.context.CalculationContext;
import com.lawding.annualleave.domain.flow.detail.CalculationDetail;

public interface LeaveCalculator<T extends  CalculationContext> {

    CalculationDetail calculate(T context);
}
