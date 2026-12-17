package com.lawding.calculationlog.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.lawding.calculationlog.dto.CalculationLogSearchCondition;
import com.lawding.calculationlog.entity.CalculationLog;
import com.lawding.calculationlog.entity.CalculationLogStatus;
import com.lawding.calculationlog.service.CalculationLogService;
import com.lawding.global.config.QuerydslConfig;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
@Import({CalculationLogService.class, QuerydslConfig.class})
class CalculationLogRepositoryTest {

    @Autowired
    private CalculationLogRepository calculationLogRepository;

    @Autowired
    private CalculationLogService calculationLogService;

    private CalculationLog log(String calculationId, String platform, Integer type,
        CalculationLogStatus status, LocalDateTime createdAt) {
        return CalculationLog.builder()
            .calculationId(calculationId)
            .platform(platform)
            .calculationType(type)
            .hireDate("2024-01-01")
            .referenceDate("2025-01-01")
            .totalLeaveDays(BigDecimal.valueOf(15.0))
            .status(status)
            .elapsedMs(10L)
            .createdAt(createdAt)
            .build();
    }

    private CalculationLogSearchCondition emptyCondition() {
        return new CalculationLogSearchCondition(null, null, null, null, null);
    }

    @Test
    @DisplayName("저장 후 최신순(created_at DESC)으로 조회된다")
    void savesAndOrdersByLatest() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 17, 12, 0);
        calculationLogRepository.save(log("old", "web", 1, CalculationLogStatus.SUCCESS,
            now.minusHours(2)));
        calculationLogRepository.save(log("new", "ios", 2, CalculationLogStatus.FAIL, now));
        calculationLogRepository.save(log("mid", "android", 1, CalculationLogStatus.SUCCESS,
            now.minusHours(1)));

        Page<CalculationLog> page = calculationLogService.search(emptyCondition(),
            CalculationLogService.latestFirst(0, 10));

        assertThat(page.getTotalElements()).isEqualTo(3);
        assertThat(page.getContent()).extracting(CalculationLog::getCalculationId)
            .containsExactly("new", "mid", "old");
    }

    @Test
    @DisplayName("상태·산정방식·플랫폼·기간 필터가 함께 동작한다")
    void filtersByCondition() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 17, 12, 0);
        calculationLogRepository.save(log("a", "web", 1, CalculationLogStatus.SUCCESS,
            now.minusDays(2)));
        calculationLogRepository.save(log("b", "web", 1, CalculationLogStatus.FAIL, now));
        calculationLogRepository.save(log("c", "ios", 2, CalculationLogStatus.FAIL, now));

        CalculationLogSearchCondition condition = new CalculationLogSearchCondition(
            CalculationLogStatus.FAIL, 1, "web", LocalDate.of(2026, 12, 17),
            LocalDate.of(2026, 12, 17));

        Page<CalculationLog> page = calculationLogService.search(condition,
            CalculationLogService.latestFirst(0, 10));

        assertThat(page.getContent()).extracting(CalculationLog::getCalculationId)
            .containsExactly("b");
    }

    @Test
    @DisplayName("페이지네이션이 동작한다")
    void paginates() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 17, 12, 0);
        for (int i = 0; i < 5; i++) {
            calculationLogRepository.save(log("log-" + i, "web", 1, CalculationLogStatus.SUCCESS,
                now.minusMinutes(i)));
        }

        Page<CalculationLog> first = calculationLogService.search(emptyCondition(),
            CalculationLogService.latestFirst(0, 2));
        Page<CalculationLog> second = calculationLogService.search(emptyCondition(),
            CalculationLogService.latestFirst(1, 2));

        assertThat(first.getTotalElements()).isEqualTo(5);
        assertThat(first.getTotalPages()).isEqualTo(3);
        assertThat(first.getContent()).extracting(CalculationLog::getCalculationId)
            .containsExactly("log-0", "log-1");
        assertThat(second.getContent()).extracting(CalculationLog::getCalculationId)
            .containsExactly("log-2", "log-3");
    }
}
