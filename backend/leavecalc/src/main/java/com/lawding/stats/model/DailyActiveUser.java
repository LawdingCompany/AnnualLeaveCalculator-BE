package com.lawding.stats.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 캘린더 DAU 중복 방지 출석부 (PostgreSQL {@code daily_active_users})
 * <p>
 * 복합 PK (record_date, user_id) — 하루에 유저 1명당 최대 1행.
 * {@code ON CONFLICT (record_date, user_id) DO NOTHING} 으로 INSERT 한 뒤, 실제로 1행이
 * 삽입됐을 때만 {@code daily_stats(stat_type = CALENDAR_DAU)} 를 +1 합니다.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PROTECTED)
@IdClass(DailyActiveUserId.class)
@Entity
@Table(name = "daily_active_users")
public class DailyActiveUser {

    @Id
    @Column(name = "record_date", length = 10, nullable = false)
    private String recordDate;

    @Id
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
}
