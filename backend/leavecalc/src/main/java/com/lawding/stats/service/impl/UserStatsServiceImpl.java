package com.lawding.stats.service.impl;

import com.lawding.stats.dto.DailyStatsDto;
import com.lawding.stats.model.DailyStats;
import com.lawding.stats.model.StatType;
import com.lawding.stats.repository.DailyStatsRepository;
import com.lawding.stats.service.UserStatsService;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 일별 통계 조회 (daily_stats).
 * <ul>
 *     <li>{@code statType=CALCULATE} (기본): 연차 계산 요청 통계 — 기존 daily_user 응답과 호환</li>
 *     <li>{@code statType=CALENDAR_DAU}: 캘린더 DAU(일별 고유 사용자) 통계</li>
 *     <li>{@code statType=ALL}: 두 구분을 모두 내려줌</li>
 * </ul>
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class UserStatsServiceImpl implements UserStatsService {

    public static final String ALL = "ALL";

    private final DailyStatsRepository repository;

    @Override
    @Transactional(readOnly = true)
    public List<DailyStatsDto> getDailyStats(String statType) {
        String normalized = (statType == null || statType.isBlank())
            ? StatType.CALCULATE.name()
            : statType.trim().toUpperCase(Locale.ROOT);

        if (ALL.equals(normalized)) {
            return repository.findAllByOrderByRecordDateAscStatTypeAsc().stream()
                .map(DailyStatsDto::from)
                .toList();
        }

        StatType type = StatType.from(normalized);
        if (type == null) {
            throw new IllegalArgumentException(
                "statType 값이 유효하지 않습니다: " + statType
                    + " (허용값: CALCULATE, CALENDAR_DAU, ALL)");
        }

        List<DailyStats> rows = repository.findByStatTypeOrderByRecordDateAsc(type.name());
        return rows.stream()
            .map(DailyStatsDto::from)
            .toList();
    }
}
