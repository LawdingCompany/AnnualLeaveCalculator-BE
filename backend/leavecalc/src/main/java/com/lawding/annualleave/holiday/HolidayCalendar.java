package com.lawding.annualleave.holiday;

import com.lawding.annualleave.domain.DatePeriod;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 연차 계산이 참조하는 법정공휴일 조회 인터페이스.
 * <p>
 * Lambda 원본의 {@code HolidayCache.findWeekdayHolidays(DatePeriod)}와 시그니처·의미가 같습니다.
 * 이름과 달리 <b>평일 필터를 하지 않고</b> 기간 안의 공휴일을 그대로 돌려줍니다(원본과 동일 —
 * 이후 계산 단계에서 평일 여부를 걸러내므로 결과가 같습니다). 이 동작을 "고치면" 안 됩니다.
 */
public interface HolidayCalendar {

    Set<LocalDate> findWeekdayHolidays(DatePeriod period);

    /** 기간 필터만 수행하는 공통 구현 (원본 HolidayCache와 동일한 필터). */
    static Set<LocalDate> inPeriod(Collection<LocalDate> holidays, DatePeriod period) {
        return holidays.stream()
            .filter(day -> !day.isBefore(period.startDate()) && !day.isAfter(period.endDate()))
            .collect(Collectors.toSet());
    }
}
