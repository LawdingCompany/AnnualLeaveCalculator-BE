package com.lawding.annualleave.strategy;


import static com.lawding.annualleave.resolver.ExplanationResolver.extractPWR;
import static com.lawding.annualleave.resolver.ExplanationResolver.resolveAll;
import static com.lawding.annualleave.mapper.AnnualLeaveMapper.toDtoList;
import static com.lawding.annualleave.mapper.AnnualLeaveMapper.toStringList;
import static com.lawding.annualleave.support.DateParseUtils.formatFiscalYear;

import com.lawding.annualleave.calculator.dispatcher.CalculationDispatcher;
import com.lawding.annualleave.domain.AnnualLeaveContext;
import com.lawding.annualleave.domain.flow.FlowResult;
import com.lawding.annualleave.resolver.ExplanationResolver;
import com.lawding.annualleave.dto.AnnualLeaveResult;
import com.lawding.annualleave.domain.flow.detail.CalculationDetail;
import com.lawding.annualleave.dto.request.NonWorkingPeriodDto;
import com.lawding.annualleave.flow.CalculationFlow;
import java.util.List;

public final class FiscalYearStrategy implements CalculationStrategy {

    private final CalculationFlow flow;

    public FiscalYearStrategy(CalculationFlow flow) {
        this.flow = flow;
    }

    /**
     * @param context 계산할 연차 정보를 담은 객체
     * @return 산정방식(회계연도)을 적용해 발생한 연차 개수
     * <p>
     */
    @Override
    public AnnualLeaveResult annualLeaveCalculate(AnnualLeaveContext context) {
        FlowResult flowResult = flow.process(context);
        CalculationDetail calculationDetail = CalculationDispatcher.calculate(flowResult);

        List<NonWorkingPeriodDto> nonWorkingPeriod = toDtoList(context.getNonWorkingPeriods());

        List<String> companyHolidays = toStringList(context.getCompanyHolidays());

        List<String> explanations = resolveAll(flowResult.getSteps(), context.getCalculationType());

        int serviceYears = flowResult.getContext().getServiceYears();
        Double prescribedWorkingRatio = extractPWR(flowResult.getContext()); // null 허용
        List<String> nonWorkingExplanations =
            ExplanationResolver.resolveNonWorkingExplanations(nonWorkingPeriod, serviceYears,
                prescribedWorkingRatio);

        return AnnualLeaveResult.builder()
            .calculationType(context.getCalculationType().name())
            .fiscalYear(formatFiscalYear(context.getFiscalYear()))
            .hireDate(context.getHireDate().toString())
            .referenceDate(context.getReferenceDate().toString())
            .nonWorkingPeriod(nonWorkingPeriod)
            .companyHolidays(companyHolidays)
            .leaveType(flowResult.getLeaveType().name())
            .calculationDetail(calculationDetail)
            .explanations(explanations)
            .nonWorkingExplanations(nonWorkingExplanations)
            .build();
    }

}
