package com.lawding.global.common.enums;

import com.fasterxml.jackson.annotation.JsonValue;

public enum Platform {
    WEB("web"),
    IOS("ios"),
    ANDROID("android");

    private final String value;

    Platform(String value) {
        this.value = value;
    }
    @JsonValue
    public String getValue() {
        return value;
    }

    public static boolean supports(String value) {
        return from(value) != null;
    }

    /** 대소문자 구분 없이 값(web/ios/android)을 Platform 으로 변환합니다. 허용값이 아니면 null. */
    public static Platform from(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        String normalized = value.trim();
        for (Platform platform : values()) {
            if (platform.value.equalsIgnoreCase(normalized)) {
                return platform;
            }
        }
        return null;
    }
}
