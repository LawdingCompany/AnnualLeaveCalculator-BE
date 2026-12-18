package com.lawding.stats.repository;

import com.lawding.stats.model.DailyActiveUser;
import com.lawding.stats.model.DailyActiveUserId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 캘린더 DAU 중복 방지 출석부 저장소 ({@code daily_active_users}).
 * <p>
 * {@code ON CONFLICT (record_date, user_id) DO NOTHING} 의 반환값(실제 삽입된 행 수)이
 * {@code 1} 일 때만 오늘 첫 방문으로 보고 {@code daily_stats} 를 +1 합니다.
 */
public interface DailyActiveUserRepository extends JpaRepository<DailyActiveUser, DailyActiveUserId> {

    @Modifying
    @Query(value = """
        INSERT INTO daily_active_users (record_date, user_id)
        VALUES (:recordDate, :userId)
        ON CONFLICT (record_date, user_id) DO NOTHING
        """, nativeQuery = true)
    int insertIfAbsent(
        @Param("recordDate") String recordDate,
        @Param("userId") Long userId
    );
}
