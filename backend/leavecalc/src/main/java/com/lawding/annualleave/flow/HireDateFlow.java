package com.lawding.annualleave.flow;


import static com.lawding.annualleave.support.AnnualLeaveHelper.*;
import static com.lawding.annualleave.support.AnnualLeaveHelper.getWorkingDaysInPeriods;

import com.lawding.annualleave.holiday.HolidayCalendar;
import com.lawding.annualleave.domain.AnnualLeaveContext;
import com.lawding.annualleave.domain.FlowStep;
import com.lawding.annualleave.domain.DatePeriod;
import com.lawding.annualleave.domain.flow.FlowResult;
import com.lawding.annualleave.domain.LeaveType;
import com.lawding.annualleave.domain.flow.context.AnnualContext;
import com.lawding.annualleave.domain.flow.context.MonthlyContext;
import com.lawding.annualleave.dto.AttendanceRate;
import com.lawding.annualleave.dto.PrescribeWorkingRatio;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class HireDateFlow implements CalculationFlow {

    /**
     * 공휴일 캐시 (Lambda의 HolidayCache static 참조 → 생성자 주입으로 전환, 계산 로직은 동일)
     */
    private final HolidayCalendar holidayCalendar;

    public HireDateFlow(HolidayCalendar holidayCalendar) {
        this.holidayCalendar = holidayCalendar;
    }

    @Override
    public FlowResult process(AnnualLeaveContext context) {
        LocalDate hireDate = context.getHireDate();
        LocalDate referenceDate = context.getReferenceDate();
        Map<Integer, List<DatePeriod>> nonWorkingPeriods = context.getNonWorkingPeriods();
        List<LocalDate> companyHoliday = context.getCompanyHolidays();
        List<DatePeriod> absentPeriods = nonWorkingPeriods.getOrDefault(2, List.of());
        List<DatePeriod> excludedPeriods = nonWorkingPeriods.getOrDefault(3, List.of());
        List<FlowStep> steps = new ArrayList<>();
        int serviceYears = calculateServiceYears(hireDate, referenceDate);
        if (serviceYears >= 3) {
            steps.add(FlowStep.SERVICE_YEARS_3_PLUS);
        }
        steps.add(FlowStep.resolveOneYearStep(hireDate, referenceDate));
        if (isBeforeOneYearFromHireDate(hireDate, referenceDate)) {
            return handleBeforeOneYear(hireDate, referenceDate, serviceYears,
                companyHoliday, absentPeriods, excludedPeriods, steps);
        }
        return handleAfterOneYear(hireDate, referenceDate, serviceYears,
            companyHoliday, absentPeriods, excludedPeriods, steps);
    }

    private FlowResult handleBeforeOneYear(LocalDate hireDate, LocalDate referenceDate,
        int serviceYears, List<LocalDate> companyHoliday, List<DatePeriod> absentPeriods,
        List<DatePeriod> excludedPeriods, List<FlowStep> steps) {

        DatePeriod accrualPeriod = getAccrualPeriod(hireDate, referenceDate);
        DatePeriod availablePeriod = getAvailablePeriod(hireDate, referenceDate);

        Set<LocalDate> statutoryHolidays = holidayCalendar.findWeekdayHolidays(
            accrualPeriod); // 산정기간 내 법정 공휴일
        Set<LocalDate> absentDays = getWorkingDaysInPeriods(accrualPeriod, absentPeriods,
            statutoryHolidays); // 순수 결근처리일
        Set<LocalDate> excludedDays = getWorkingDaysInPeriods(accrualPeriod, excludedPeriods,
            statutoryHolidays); // 순수 소정근로제외일
        Set<LocalDate> companyHolidays = getWorkingDaysInCompanyHolidays(accrualPeriod,
            companyHoliday, statutoryHolidays); // 순수 회사자체휴일

        MonthlyContext context = MonthlyContext.builder()
            .serviceYears(serviceYears)
            .accrualPeriod(accrualPeriod)
            .availablePeriod(availablePeriod)
            .absentDays(absentDays)
            .excludedDays(excludedDays)
            .companyHolidays(companyHolidays)
            .statutoryHolidays(statutoryHolidays)
            .build();

        return FlowResult.builder()
            .steps(steps)
            .leaveType(LeaveType.MONTHLY)
            .context(context)
            .build();
    }

    private FlowResult handleAfterOneYear(LocalDate hireDate, LocalDate referenceDate,
        int serviceYears, List<LocalDate> companyHoliday, List<DatePeriod> absentPeriods,
        List<DatePeriod> excludedPeriods, List<FlowStep> steps) {

        DatePeriod accrualPeriod = getAccrualPeriod(hireDate, referenceDate);
        DatePeriod availablePeriod = getAvailablePeriod(hireDate, referenceDate);

        Set<LocalDate> statutoryHolidays = holidayCalendar.findWeekdayHolidays(accrualPeriod);
        int prescribedWorkingDays = countPrescribedWorkingDays(accrualPeriod, statutoryHolidays);
        Set<LocalDate> absentDays = getWorkingDaysInPeriods(accrualPeriod, absentPeriods,
            statutoryHolidays); // 순수 결근처리일
        Set<LocalDate> excludedDays = new HashSet<>(
            getWorkingDaysInPeriods(accrualPeriod, excludedPeriods,
                statutoryHolidays)); // 순수 소정근로제외일
        Set<LocalDate> companyHolidays = new HashSet<>(
            getWorkingDaysInCompanyHolidays(accrualPeriod,
                companyHoliday, statutoryHolidays)); // 순수 회사자체휴일
        excludedDays.addAll(companyHolidays);
        AttendanceRate attendanceRate = calculateAttendanceRate(prescribedWorkingDays, absentDays,
            excludedDays);
        PrescribeWorkingRatio prescribeWorkingRatio = calculatePrescribedWorkingRatio(
            prescribedWorkingDays,
            excludedDays.size());
        if (attendanceRate.isUnderMinimumARRatio()) {
            steps.add(FlowStep.UNDER_AR);
            steps.add(FlowStep.stepPWR(prescribeWorkingRatio));

            MonthlyContext context = MonthlyContext.builder()
                .serviceYears(serviceYears)
                .accrualPeriod(accrualPeriod)
                .availablePeriod(availablePeriod)
                .absentDays(absentDays)
                .excludedDays(excludedDays)
                .companyHolidays(companyHolidays)
                .statutoryHolidays(statutoryHolidays)
                .attendanceRate(attendanceRate)
                .prescribedWorkingRatio(prescribeWorkingRatio)
                .build();

            return FlowResult.builder()
                .steps(steps)
                .leaveType(LeaveType.MONTHLY)
                .context(context)
                .build();

        }
        steps.add(FlowStep.OVER_AR);
        steps.add(FlowStep.stepPWR(prescribeWorkingRatio));

        AnnualContext context = AnnualContext.builder()
            .serviceYears(serviceYears)
            .accrualPeriod(accrualPeriod)
            .availablePeriod(availablePeriod)
            .attendanceRate(attendanceRate)
            .prescribedWorkingRatio(prescribeWorkingRatio)
            .build();

        return FlowResult.builder()
            .steps(steps)
            .leaveType(LeaveType.ANNUAL)
            .context(context)
            .build();
    }

    /**
     * 근속연수를 계산하는 함수
     *
     * @param startDate 시작일
     * @param endDate   종료일
     * @return 근속연수
     */
    @Override
    public int calculateServiceYears(LocalDate startDate, LocalDate endDate) {
        return Period.between(startDate, endDate).getYears();
    }

    /**
     * 입사일과 기준일을 바탕으로 해당 시점의 연차 산정 대상 기간을 계산합니다.
     *
     * @param hireDate      입사일
     * @param referenceDate 기준일
     * @return 연차 산정 단위 기간 [시작일, 종료일]
     */
    private DatePeriod getAccrualPeriod(LocalDate hireDate, LocalDate referenceDate) {
        int serviceYears = calculateServiceYears(hireDate, referenceDate);

        // 1. 입사 1년 미만 (월차 산정 구간)
        if (serviceYears < 1) {
            // [입사일 ~ 기준일 전날] 까지의 근태를 확인하여 월차를 계산
            return new DatePeriod(hireDate, referenceDate.minusDays(1));
        }

        // 2. 입사 1년 이상 (연차 산정 구간)
        // 기준일 직전에 완료된 '만 1년' 단위의 시작일과 종료일을 계산
        int years = serviceYears - 1;
        LocalDate start = hireDate.plusYears(years);
        LocalDate end = start.plusYears(1).minusDays(1);

        return new DatePeriod(start, end);
    }

    private DatePeriod getAvailablePeriod(LocalDate hireDate, LocalDate referenceDate) {
        LocalDate hireDateThisYear = LocalDate.of(
            referenceDate.getYear(),
            hireDate.getMonth(),
            hireDate.getDayOfMonth()
        );

        LocalDate nextHireDate;
        if (referenceDate.isBefore(hireDateThisYear)) {
            nextHireDate = hireDateThisYear;
        } else {
            nextHireDate = hireDateThisYear.plusYears(1);
        }

        LocalDate endDate = nextHireDate.minusDays(1);
        return new DatePeriod(referenceDate, endDate);
    }
}

