package com.lawding.annualleave.holiday;

import com.lawding.annualleave.domain.DatePeriod;
import com.lawding.calendar.holiday.model.Holiday;
import com.lawding.calendar.holiday.repository.HolidayRepository;
import jakarta.annotation.PostConstruct;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * PostgreSQL {@code holidays} 테이블을 애플리케이션 기동 시 1회 읽어 메모리에 보관하는 공휴일 캐시.
 * <p>
 * Lambda 원본은 콜드스타트 때 DynamoDB {@code holidays} 테이블을 스캔해 static {@code List<LocalDate>}에
 * 담아 두었습니다. 이식하면서 저장소만 JPA로 바뀌었고, 조회·필터 동작은 동일합니다.
 * <ul>
 *     <li>적재 시점: 부팅 1회({@code @PostConstruct}) — 이후에는 {@link #reload()}로만 갱신</li>
 *     <li>공휴일이 0건이면 기동 실패(fail-fast): 공휴일 없이 계산되면 소정근로일이 부풀어 조용히 틀린 값이 나갑니다.
 *     Lambda도 초기화 예외로 사실상 같은 동작이었습니다.</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HolidayCalendarCache implements HolidayCalendar {

    private final HolidayRepository holidayRepository;

    /** 기동 시 1회 적재되는 공휴일 목록(날짜 오름차순). reload()에서만 교체됩니다. */
    private volatile List<LocalDate> holidays = List.of();

    @PostConstruct
    void load() {
        reload();
    }

    /**
     * holidays 테이블을 다시 읽어 캐시를 교체합니다. (추후 관리자/스케줄에서 호출 가능)
     */
    public void reload() {
        List<LocalDate> loaded = holidayRepository.findAll().stream()
            .map(Holiday::getHolidayDate) // VARCHAR(10) "YYYY-MM-DD"
            .map(LocalDate::parse)
            .sorted()
            .toList();

        if (loaded.isEmpty()) {
            throw new IllegalStateException(
                "[annual-leave] 공휴일 캐시가 비어 있습니다. holidays 테이블을 확인하세요. (기동 중단)");
        }

        this.holidays = loaded;
        log.info("[annual-leave] 공휴일 캐시 적재 완료: {}건 ({} ~ {})",
            loaded.size(), loaded.get(0), loaded.get(loaded.size() - 1));
    }

    /**
     * 기간 내 공휴일을 그대로 반환합니다. (원본 HolidayCache와 동일 — 평일 필터 없음)
     */
    @Override
    public Set<LocalDate> findWeekdayHolidays(DatePeriod period) {
        return HolidayCalendar.inPeriod(holidays, period);
    }

    /** 현재 적재된 공휴일 건수 (로그·검증용) */
    public int size() {
        return holidays.size();
    }
}
