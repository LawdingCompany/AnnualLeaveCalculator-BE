package com.lawding.calendar.holiday.repository;

import com.lawding.calendar.holiday.model.Holiday;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 공휴일 저장소 (DynamoDB scan → JPA)
 * holiday_date 는 "YYYY-MM-DD" 문자열이라 사전순 비교가 곧 날짜 비교가 된다.
 */
public interface HolidayRepository extends JpaRepository<Holiday, String> {

    List<Holiday> findByHolidayDateStartingWithOrderByHolidayDateAsc(String prefix);

    List<Holiday> findByHolidayDateBetweenOrderByHolidayDateAsc(String startDate, String endDate);

    /**
     * 특정 연도의 공휴일 조회 ex) findByYear(2024) → "2024" 로 시작하는 항목 전체
     */
    default List<Holiday> findByYear(int year) {
        return findByHolidayDateStartingWithOrderByHolidayDateAsc(String.valueOf(year));
    }

    /**
     * 시작 연도 ~ 끝 연도 범위의 공휴일 조회 ex) findByYearRange(2023, 2025) → "2023-01-01" ~ "2025-12-31" 범위
     */
    default List<Holiday> findByYearRange(int startYear, int endYear) {
        return findByHolidayDateBetweenOrderByHolidayDateAsc(
            startYear + "-01-01",
            endYear + "-12-31"
        );
    }
}
