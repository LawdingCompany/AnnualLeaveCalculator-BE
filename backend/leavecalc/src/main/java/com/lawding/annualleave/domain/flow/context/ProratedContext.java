package com.lawding.annualleave.domain.flow.context;

import com.lawding.annualleave.domain.DatePeriod;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

@Getter
@SuperBuilder
@ToString
public class ProratedContext extends CalculationContext{
    private final BigDecimal prescribedWorkingRatioForProrated;
}
