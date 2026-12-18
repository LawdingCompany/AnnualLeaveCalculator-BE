package com.lawding.stats.service;

import com.lawding.stats.dto.DailyStatsDto;
import java.util.List;

public interface UserStatsService {

    /** statType: CALCULATE(기본) / CALENDAR_DAU / ALL */
    List<DailyStatsDto> getDailyStats(String statType);
}
