package com.lawding.stats.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lawding.stats.model.DailyStats;
import com.lawding.stats.repository.DailyStatsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * GET /stats 통합 검증 (H2, 테스트 프로필) — daily_stats 엔티티 매핑과 statType 필터.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserStatsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DailyStatsRepository dailyStatsRepository;

    @BeforeEach
    void setUp() {
        dailyStatsRepository.deleteAll();
        dailyStatsRepository.save(row("2026-12-17", "CALCULATE", 3, 2, 1));
        dailyStatsRepository.save(row("2026-12-17", "CALENDAR_DAU", 0, 4, 1));
        dailyStatsRepository.save(row("2026-12-18", "CALCULATE", 5, 0, 0));
    }

    private DailyStats row(String date, String statType, int web, int ios, int android) {
        DailyStats stats = new DailyStats();
        stats.setRecordDate(date);
        stats.setStatType(statType);
        stats.setWeb(web);
        stats.setIos(ios);
        stats.setAndroid(android);
        return stats;
    }

    @Test
    @DisplayName("기본 호출(GET /stats)은 CALCULATE 만 기존 형식(+statType)으로 내려준다")
    void defaultReturnsCalculate() throws Exception {
        mockMvc.perform(get("/stats").header("X-Platform", "web"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(2))
            .andExpect(jsonPath("$.data[0].recordDate").value("2026-12-17"))
            .andExpect(jsonPath("$.data[0].statType").value("CALCULATE"))
            .andExpect(jsonPath("$.data[0].web").value(3))
            .andExpect(jsonPath("$.data[1].recordDate").value("2026-12-18"));
    }

    @Test
    @DisplayName("statType=CALENDAR_DAU 는 DAU 행만 내려준다")
    void returnsCalendarDau() throws Exception {
        mockMvc.perform(get("/stats").header("X-Platform", "web")
                .param("statType", "CALENDAR_DAU"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(1))
            .andExpect(jsonPath("$.data[0].statType").value("CALENDAR_DAU"))
            .andExpect(jsonPath("$.data[0].ios").value(4));
    }

    @Test
    @DisplayName("statType=ALL 은 두 구분을 모두 내려준다")
    void returnsAll() throws Exception {
        mockMvc.perform(get("/stats").header("X-Platform", "web").param("statType", "ALL"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(3));
    }

    @Test
    @DisplayName("관리자 경로 /admin/stats 도 같은 응답을 내려준다")
    void adminPathAlsoWorks() throws Exception {
        mockMvc.perform(get("/admin/stats").header("X-Platform", "web")
                .param("statType", "ALL"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(3));
    }

    @Test
    @DisplayName("허용되지 않은 statType 은 400 / 1000")
    void invalidStatType() throws Exception {
        mockMvc.perform(get("/stats").header("X-Platform", "web").param("statType", "DAU"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value(1000))
            .andExpect(jsonPath("$.message")
                .value("statType 값이 유효하지 않습니다: DAU (허용값: CALCULATE, CALENDAR_DAU, ALL)"));
    }
}
