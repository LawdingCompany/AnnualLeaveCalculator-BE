package com.lawding.annualleave.domain.flow;

import com.lawding.annualleave.domain.FlowStep;
import com.lawding.annualleave.domain.DatePeriod;
import com.lawding.annualleave.domain.LeaveType;
import com.lawding.annualleave.domain.flow.context.CalculationContext;
import java.util.List;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

@SuperBuilder
@Getter
@ToString
public class FlowResult {
    private final List<FlowStep> steps;
    private final LeaveType leaveType;
    private final CalculationContext context;
}
