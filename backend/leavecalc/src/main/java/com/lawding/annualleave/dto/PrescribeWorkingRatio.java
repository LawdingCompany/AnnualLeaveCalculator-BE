package com.lawding.annualleave.dto;

import static com.lawding.annualleave.support.AnnualLeaveConstants.MINIMUM_WORK_RATIO;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record PrescribeWorkingRatio(
    int numerator,
    int denominator,
    BigDecimal rate
) {

    private static final BigDecimal MINIMUM_PWR_RATIO = BigDecimal.valueOf(MINIMUM_WORK_RATIO);

    public boolean isUnderMinimumPWRRatio() {
        return rate.compareTo(MINIMUM_PWR_RATIO) < 0;
    }

}
