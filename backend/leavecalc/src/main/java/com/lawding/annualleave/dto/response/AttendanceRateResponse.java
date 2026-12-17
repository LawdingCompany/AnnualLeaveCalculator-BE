package com.lawding.annualleave.dto.response;

import com.lawding.annualleave.dto.AttendanceRate;
import java.math.RoundingMode;

public record AttendanceRateResponse(
    int numerator,
    int denominator,
    double rate
) {

    public static AttendanceRateResponse from(AttendanceRate ar) {
        if (ar == null) {
            return null;
        }
        return new AttendanceRateResponse(
            ar.numerator(),
            ar.denominator(),
            ar.rate().setScale(2, RoundingMode.DOWN).doubleValue()
        );
    }
}
