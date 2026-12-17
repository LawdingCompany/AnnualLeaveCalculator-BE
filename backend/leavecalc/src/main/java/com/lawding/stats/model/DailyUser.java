package com.lawding.stats.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 일별 방문자 집계 (기존 DynamoDB `daily_user` 테이블 → PostgreSQL `daily_user`)
 * PK: record_date (VARCHAR(10), 예: "2026-12-10")
 */
@Entity
@Table(name = "daily_user")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PROTECTED)
public class DailyUser {

    @Id
    @Column(name = "record_date", length = 10, nullable = false)
    private String recordDate;

    @Column(name = "web", nullable = false)
    private int web;

    @Column(name = "ios", nullable = false)
    private int ios;

    @Column(name = "android", nullable = false)
    private int android;
}
