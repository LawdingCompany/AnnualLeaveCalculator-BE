package com.lawding.annualleave.domain.flow.context;

import com.lawding.annualleave.domain.DatePeriod;
import java.time.LocalDate;
import java.util.Set;
import lombok.Builder;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

@Getter
@SuperBuilder
@ToString
public class MonthlyContext extends CalculationContext {

    private final Set<LocalDate> absentDays;
    private final Set<LocalDate> excludedDays;
    private final Set<LocalDate> companyHolidays;
    private final Set<LocalDate> statutoryHolidays;
}
