package com.lawding.calendar.holiday.model;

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
 * 공휴일 (기존 DynamoDB `holidays` 테이블 → PostgreSQL `holidays`)
 * PK: holiday_date (VARCHAR(10), 예: "2024-03-01")
 */
@Entity
@Table(name = "holidays")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PROTECTED)
public class Holiday {

    @Id
    @Column(name = "holiday_date", length = 10, nullable = false)
    private String holidayDate;

    @Column(name = "holiday_name", length = 100, nullable = false)
    private String holidayName;
}
