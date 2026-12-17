package com.lawding.annualleave.calculator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import com.lawding.annualleave.domain.flow.context.MonthlyAndProratedContext;
import com.lawding.annualleave.domain.flow.context.MonthlyContext;
import com.lawding.annualleave.domain.flow.context.ProratedContext;
import com.lawding.annualleave.domain.flow.detail.CalculationDetail;
import com.lawding.annualleave.domain.flow.detail.MonthlyDetail;
import com.lawding.annualleave.domain.flow.detail.ProratedDetail;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class MonthlyAndProratedCalculatorTest {

    @Test
    @DisplayName("monthly and prorated totals are summed with two-decimal precision")
    void calculate_whenDoubleSumHasFloatingPointNoise_thenReturnsTwoDecimalTotal() {
        MonthlyCalculator monthlyCalculator = Mockito.mock(MonthlyCalculator.class);
        ProratedCalculator proratedCalculator = Mockito.mock(ProratedCalculator.class);
        MonthlyAndProratedCalculator calculator =
            new MonthlyAndProratedCalculator(monthlyCalculator, proratedCalculator);

        MonthlyContext monthlyContext = MonthlyContext.builder().build();
        ProratedContext proratedContext = ProratedContext.builder().build();
        MonthlyDetail monthlyDetail = MonthlyDetail.builder()
            .totalLeaveDays(6.0)
            .build();
        ProratedDetail proratedDetail = ProratedDetail.builder()
            .totalLeaveDays(7.78)
            .build();

        when(monthlyCalculator.calculate(monthlyContext)).thenReturn(monthlyDetail);
        when(proratedCalculator.calculate(proratedContext)).thenReturn(proratedDetail);

        CalculationDetail result = calculator.calculate(MonthlyAndProratedContext.builder()
            .monthlyContext(monthlyContext)
            .proratedContext(proratedContext)
            .build());

        assertEquals(13.78, result.getTotalLeaveDays());
    }
}
