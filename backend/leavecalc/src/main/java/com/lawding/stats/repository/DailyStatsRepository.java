package com.lawding.stats.repository;

import com.lawding.stats.model.DailyStats;
import com.lawding.stats.model.DailyStatsId;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 일별 통합 통계 저장소 ({@code daily_stats}).
 * <p>
 * 증감은 PostgreSQL native upsert 로만 수행합니다.
 * {@code ON CONFLICT (record_date, stat_type) DO UPDATE} — 오늘 행이 없으면 INSERT, 있으면 플랫폼 컬럼 +1.
 */
public interface DailyStatsRepository extends JpaRepository<DailyStats, DailyStatsId> {

    List<DailyStats> findByStatTypeOrderByRecordDateAsc(String statType);

    List<DailyStats> findAllByOrderByRecordDateAscStatTypeAsc();

    @Modifying
    @Query(value = """
        INSERT INTO daily_stats (record_date, stat_type, web, ios, android)
        VALUES (:recordDate, :statType, :web, :ios, :android)
        ON CONFLICT (record_date, stat_type) DO UPDATE
        SET web = daily_stats.web + EXCLUDED.web,
            ios = daily_stats.ios + EXCLUDED.ios,
            android = daily_stats.android + EXCLUDED.android
        """, nativeQuery = true)
    int upsertIncrement(
        @Param("recordDate") String recordDate,
        @Param("statType") String statType,
        @Param("web") int web,
        @Param("ios") int ios,
        @Param("android") int android
    );
}
