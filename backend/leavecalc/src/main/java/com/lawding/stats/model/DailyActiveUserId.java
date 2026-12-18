package com.lawding.stats.model;

import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** {@link DailyActiveUser} 복합 키 (record_date, user_id) */
@Getter
@EqualsAndHashCode
@NoArgsConstructor
@AllArgsConstructor
public class DailyActiveUserId implements Serializable {

    private String recordDate;
    private Long userId;
}
