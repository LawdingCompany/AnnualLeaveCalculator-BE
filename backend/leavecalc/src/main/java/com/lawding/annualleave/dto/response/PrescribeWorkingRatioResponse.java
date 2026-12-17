package com.lawding.annualleave.dto.response;

import com.lawding.annualleave.dto.AttendanceRate;
import com.lawding.annualleave.dto.PrescribeWorkingRatio;
import java.math.BigDecimal;
import java.math.RoundingMode;

public record PrescribeWorkingRatioResponse(
    int numerator,
    int denominator,
    double rate
) {

    public static PrescribeWorkingRatioResponse from(PrescribeWorkingRatio pwr) {
        if (pwr == null) {
            return null;
        }
        return new PrescribeWorkingRatioResponse(
            pwr.numerator(),
            pwr.denominator(),
            pwr.rate().setScale(2, RoundingMode.DOWN).doubleValue()
        );
    }
}
