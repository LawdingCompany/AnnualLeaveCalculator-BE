package com.lawding.annualleave.domain.flow.detail;

import static com.lawding.annualleave.support.AnnualLeaveConstants.BASE_ANNUAL_LEAVE;

import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

@Getter
@SuperBuilder
@ToString
public class AnnualDetail extends CalculationDetail {

    private final int baseAnnualLeave = BASE_ANNUAL_LEAVE;
    private final int additionalLeave;
}
