package com.lawding.stats.model;

import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** {@link DailyStats} 복합 키 (record_date, stat_type) */
@Getter
@EqualsAndHashCode
@NoArgsConstructor
@AllArgsConstructor
public class DailyStatsId implements Serializable {

    private String recordDate;
    private String statType;
}
