package com.lawding.annualleave.domain.flow.detail;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.lawding.annualleave.domain.DatePeriod;
import com.lawding.annualleave.dto.response.AttendanceRateResponse;
import com.lawding.annualleave.dto.response.PrescribeWorkingRatioResponse;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Getter
@SuperBuilder
@ToString
public abstract class CalculationDetail {
    private final DatePeriod accrualPeriod;
    private final DatePeriod availablePeriod;
    private final AttendanceRateResponse attendanceRate;
    private final PrescribeWorkingRatioResponse prescribedWorkingRatio;
    private final int serviceYears;
    private final double totalLeaveDays;
}
