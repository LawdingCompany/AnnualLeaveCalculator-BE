package com.lawding.annualleave.holiday;

import com.lawding.annualleave.domain.DatePeriod;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * 테스트용 공휴일 스텁.
 * <p>
 * Lambda 테스트는 {@code HolidayCache.HOLIDAYS} static 필드에 리플렉션으로 2024년 공휴일을 주입했지만,
 * BE에서는 {@link HolidayCalendar}를 생성자로 주입하므로 스텁을 넘깁니다. 값은 Lambda 테스트와 동일한 2024년 19건입니다.
 */
public class HolidayCalendarStub implements HolidayCalendar {

    private static final List<LocalDate> HOLIDAYS_2024 = List.of(
        LocalDate.of(2024, 1, 1),
        LocalDate.of(2024, 2, 9),
        LocalDate.of(2024, 2, 10),
        LocalDate.of(2024, 2, 11),
        LocalDate.of(2024, 2, 12),
        LocalDate.of(2024, 3, 1),
        LocalDate.of(2024, 4, 10),
        LocalDate.of(2024, 5, 5),
        LocalDate.of(2024, 5, 6),
        LocalDate.of(2024, 5, 15),
        LocalDate.of(2024, 6, 6),
        LocalDate.of(2024, 8, 15),
        LocalDate.of(2024, 9, 16),
        LocalDate.of(2024, 9, 17),
        LocalDate.of(2024, 9, 18),
        LocalDate.of(2024, 10, 1),
        LocalDate.of(2024, 10, 3),
        LocalDate.of(2024, 10, 9),
        LocalDate.of(2024, 12, 25)
    );

    private final List<LocalDate> holidays;

    public HolidayCalendarStub(List<LocalDate> holidays) {
        this.holidays = holidays;
    }

    /** Lambda 테스트·골든 케이스와 같은 2024년 공휴일 19건 스텁 */
    public static HolidayCalendarStub of2024() {
        return new HolidayCalendarStub(HOLIDAYS_2024);
    }

    public static List<LocalDate> holidays2024() {
        return HOLIDAYS_2024;
    }

    @Override
    public Set<LocalDate> findWeekdayHolidays(DatePeriod period) {
        return HolidayCalendar.inPeriod(holidays, period);
    }
}
