package com.lawding.stats.model;

/**
 * 일별 통계 구분값 (daily_stats.stat_type)
 * <ul>
 *     <li>{@link #CALCULATE}: {@code POST /annual-leaves/calculate} 요청 수 (기존 daily_user 이력 포함)</li>
 *     <li>{@link #CALENDAR_DAU}: 로그인 사용자의 인증 API 일별 고유 방문자 수 (daily_active_users 기준)</li>
 * </ul>
 */
public enum StatType {
    CALCULATE,
    CALENDAR_DAU;

    /** 대소문자 구분 없이 stat_type 문자열을 enum 으로 변환합니다. (허용값이 아니면 null) */
    public static StatType from(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim().toUpperCase();
        for (StatType type : values()) {
            if (type.name().equals(normalized)) {
                return type;
            }
        }
        return null;
    }
}
