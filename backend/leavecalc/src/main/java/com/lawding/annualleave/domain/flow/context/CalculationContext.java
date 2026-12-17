package com.lawding.annualleave.domain.flow.context;

import com.lawding.annualleave.domain.DatePeriod;
import com.lawding.annualleave.dto.AttendanceRate;
import com.lawding.annualleave.dto.PrescribeWorkingRatio;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

@Getter
@SuperBuilder
@ToString
public abstract class CalculationContext {
    private final int serviceYears;
    private final DatePeriod accrualPeriod;
    private final DatePeriod availablePeriod;
    private final AttendanceRate attendanceRate;
    private final PrescribeWorkingRatio prescribedWorkingRatio;
}
