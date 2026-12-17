package com.lawding.annualleave.dto;

import static com.lawding.annualleave.support.AnnualLeaveConstants.MINIMUM_WORK_RATIO;

import java.math.BigDecimal;

public record AttendanceRate(
    int numerator,
    int denominator,
    BigDecimal rate
) {

    private static final BigDecimal MINIMUM_AR_RATIO = BigDecimal.valueOf(MINIMUM_WORK_RATIO);

    public boolean isUnderMinimumARRatio() {
        return rate.compareTo(MINIMUM_AR_RATIO) < 0;
    }


}
