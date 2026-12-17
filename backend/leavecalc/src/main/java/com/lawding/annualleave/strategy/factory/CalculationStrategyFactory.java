package com.lawding.annualleave.strategy.factory;

import com.lawding.annualleave.domain.AnnualLeaveContext;
import com.lawding.annualleave.flow.FiscalYearFlow;
import com.lawding.annualleave.flow.HireDateFlow;
import com.lawding.annualleave.holiday.HolidayCalendar;
import com.lawding.annualleave.strategy.CalculationStrategy;
import com.lawding.annualleave.strategy.FiscalYearStrategy;
import com.lawding.annualleave.strategy.HireDateStrategy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 산정방식(입사일 / 회계연도)에 따라 계산 전략을 고르는 팩토리.
 * <p>
 * Lambda 원본은 static 팩토리에서 {@code new HireDateFlow()}·{@code new FiscalYearFlow()}를 직접 만들었지만,
 * 공휴일 캐시가 주입 대상이 되었으므로 빈으로 등록해 {@link HolidayCalendar}를 넘겨줍니다.
 * 분기 자체(switch)는 원본과 동일합니다.
 */
@Component
@RequiredArgsConstructor
public class CalculationStrategyFactory {

    private final HolidayCalendar holidayCalendar;

    public CalculationStrategy from(AnnualLeaveContext context) {
        return switch (context.getCalculationType()) {
            case HIRE_DATE -> new HireDateStrategy(new HireDateFlow(holidayCalendar));
            case FISCAL_YEAR -> new FiscalYearStrategy(new FiscalYearFlow(holidayCalendar));
        };
    }

}
