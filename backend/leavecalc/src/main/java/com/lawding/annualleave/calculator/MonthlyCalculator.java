package com.lawding.annualleave.calculator;

import static com.lawding.annualleave.support.AnnualLeaveConstants.MAX_MONTHLY_LEAVE;

import com.lawding.annualleave.domain.DatePeriod;
import com.lawding.annualleave.domain.MonthlyLeaveRecord;
import com.lawding.annualleave.domain.flow.context.MonthlyContext;
import com.lawding.annualleave.domain.flow.detail.CalculationDetail;
import com.lawding.annualleave.domain.flow.detail.MonthlyDetail;
import com.lawding.annualleave.dto.response.AttendanceRateResponse;
import com.lawding.annualleave.dto.response.PrescribeWorkingRatioResponse;
import com.lawding.annualleave.support.AnnualLeaveHelper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class MonthlyCalculator implements LeaveCalculator<MonthlyContext> {

    @Override
    public CalculationDetail calculate(MonthlyContext context) {
        DatePeriod period = context.getAccrualPeriod();
        Set<LocalDate> absentDays = context.getAbsentDays();
        Set<LocalDate> excludedDays = new HashSet<>(context.getExcludedDays());
        Set<LocalDate> companyHolidays = new HashSet<>(context.getCompanyHolidays());
        Set<LocalDate> statutoryHolidays = context.getStatutoryHolidays();
        excludedDays.addAll(companyHolidays);
        List<MonthlyLeaveRecord> records = new ArrayList<>();
        double totalMonthlyLeaves = 0.0;
        LocalDate currentStart = period.startDate();

        while (totalMonthlyLeaves < MAX_MONTHLY_LEAVE) {
            LocalDate currentEnd = currentStart.plusMonths(1).minusDays(1);
            if (currentEnd.isAfter(period.endDate())) {
                break;
            }

            // 간격 내 소정근로일
            Set<LocalDate> prescribedSet = currentStart
                .datesUntil(currentEnd.plusDays(1))
                .filter(AnnualLeaveHelper::isWeekday)
                .filter(day -> !statutoryHolidays.contains(day))
                .collect(Collectors.toSet());

            int denominator = prescribedSet.size();
            BigDecimal granted = BigDecimal.ZERO;

            if (denominator > 0) {

                boolean hasAbsence = absentDays.stream()
                    .anyMatch(prescribedSet::contains);

                if (!hasAbsence) {
                    int excludedDay = (int) excludedDays.stream()
                        .filter(prescribedSet::contains)
                        .count();

                    int attendanceDays = denominator - excludedDay;
                    granted = BigDecimal.valueOf(attendanceDays)
                        .divide(BigDecimal.valueOf(denominator), 2, RoundingMode.UP);
                }

            }

            double scaledGrant = granted.setScale(2, RoundingMode.UP).doubleValue();
            records.add(
                MonthlyLeaveRecord.builder()
                    .period(new DatePeriod(currentStart, currentEnd))
                    .monthlyLeave(scaledGrant)
                    .build()
            );

            totalMonthlyLeaves = Math.min(MAX_MONTHLY_LEAVE, totalMonthlyLeaves + scaledGrant);
            if (totalMonthlyLeaves >= MAX_MONTHLY_LEAVE) {
                break;
            }

            currentStart = currentEnd.plusDays(1);
        }

        return MonthlyDetail.builder()
            .accrualPeriod(context.getAccrualPeriod())
            .availablePeriod(context.getAvailablePeriod())
            .attendanceRate(AttendanceRateResponse.from(context.getAttendanceRate()))
            .prescribedWorkingRatio(
                PrescribeWorkingRatioResponse.from(context.getPrescribedWorkingRatio()))
            .serviceYears(context.getServiceYears())
            .records(records)
            .totalLeaveDays(totalMonthlyLeaves)
            .build();
    }
}
