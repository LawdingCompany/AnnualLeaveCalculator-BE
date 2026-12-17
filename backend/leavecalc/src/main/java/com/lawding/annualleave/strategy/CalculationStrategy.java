package com.lawding.annualleave.strategy;

import com.lawding.annualleave.domain.AnnualLeaveContext;
import com.lawding.annualleave.dto.AnnualLeaveResult;

public sealed interface CalculationStrategy permits HireDateStrategy, FiscalYearStrategy {
    AnnualLeaveResult annualLeaveCalculate(AnnualLeaveContext annualLeaveContext);
}