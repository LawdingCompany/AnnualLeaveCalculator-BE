package com.lawding.stats.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 일별 통합 통계 (PostgreSQL {@code daily_stats})
 * <p>
 * 복합 PK: (record_date, stat_type)
 * <ul>
 *     <li>record_date: KST 기준 yyyy-MM-dd (VARCHAR(10))</li>
 *     <li>stat_type: {@link StatType} 이름 ({@code CALCULATE} / {@code CALENDAR_DAU})</li>
 *     <li>web / ios / android: 플랫폼별 카운트</li>
 * </ul>
 * 증감은 {@code DailyStatsRepository.upsertIncrement} 의 native upsert(ON CONFLICT DO UPDATE)로만 수행합니다.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PROTECTED)
@IdClass(DailyStatsId.class)
@Entity
@Table(name = "daily_stats")
public class DailyStats {

    @Id
    @Column(name = "record_date", length = 10, nullable = false)
    private String recordDate;

    @Id
    @Column(name = "stat_type", length = 30, nullable = false)
    private String statType;

    @Column(name = "web", nullable = false)
    private int web;

    @Column(name = "ios", nullable = false)
    private int ios;

    @Column(name = "android", nullable = false)
    private int android;
}
