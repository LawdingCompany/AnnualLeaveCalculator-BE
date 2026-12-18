package com.lawding.appversion.controller;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lawding.appversion.dto.AppVersionInfo;
import com.lawding.appversion.service.AppVersionService;
import com.lawding.global.common.enums.Platform;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * GET /app/version-check 8케이스 — 파라미터 누락/오값이 500 이 아닌 400 으로,
 * 그리고 어떤 오류가 어떤 에러코드로 나가는지 고정합니다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AppVersionControllerTest {

    private static final String URL = "/app/version-check";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AppVersionService appVersionService;

    @Test
    @DisplayName("1) 정상 요청 → 200")
    void success() throws Exception {
        given(appVersionService.checkVersion(Platform.IOS, "1.0.0"))
            .willReturn(new AppVersionInfo(
                "ios", "1.2.0", "1.0.0", false, "업데이트 안내", "https://example.com/ios"));

        mockMvc.perform(get(URL)
                .header("X-Platform", "web")
                .param("platform", "ios")
                .param("client-version", "1.0.0"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("success"))
            .andExpect(jsonPath("$.data.platform").value("ios"))
            .andExpect(jsonPath("$.data.currentVersion").value("1.2.0"))
            .andExpect(jsonPath("$.data.forceUpdate").value(false));
    }

    @Test
    @DisplayName("2) platform 파라미터 누락 → 400 / 1000")
    void missingPlatformParam() throws Exception {
        mockMvc.perform(get(URL)
                .header("X-Platform", "web")
                .param("client-version", "1.0.0"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value(1000))
            .andExpect(jsonPath("$.message").value("필수 요청 파라미터가 누락되었습니다: platform"));
    }

    @Test
    @DisplayName("3) client-version 파라미터 누락 → 400 / 1000")
    void missingClientVersionParam() throws Exception {
        mockMvc.perform(get(URL)
                .header("X-Platform", "web")
                .param("platform", "ios"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value(1000))
            .andExpect(jsonPath("$.message").value("필수 요청 파라미터가 누락되었습니다: client-version"));
    }

    @Test
    @DisplayName("4) platform=macos → 400 / 1000 (X-Platform 헤더 오류 1004 아님)")
    void invalidPlatformParamLabeledAsInput() throws Exception {
        mockMvc.perform(get(URL)
                .header("X-Platform", "web")
                .param("platform", "macos")
                .param("client-version", "1.0.0"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value(1000))
            .andExpect(jsonPath("$.message")
                .value("platform 값이 유효하지 않습니다: macos (허용값: web, ios, android)"));
    }

    @Test
    @DisplayName("5) platform 빈 값 → 400 / 1000")
    void blankPlatformParam() throws Exception {
        mockMvc.perform(get(URL)
                .header("X-Platform", "web")
                .param("platform", "")
                .param("client-version", "1.0.0"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value(1000));
    }

    @Test
    @DisplayName("6) client-version 형식 오류 → 400 / 1001")
    void invalidClientVersionFormat() throws Exception {
        mockMvc.perform(get(URL)
                .header("X-Platform", "web")
                .param("platform", "ios")
                .param("client-version", "1.0"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value(1001));
    }

    @Test
    @DisplayName("7) X-Platform 헤더 누락 → 400 / 1003")
    void missingPlatformHeader() throws Exception {
        mockMvc.perform(get(URL)
                .param("platform", "ios")
                .param("client-version", "1.0.0"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value(1003));
    }

    @Test
    @DisplayName("8) X-Platform 헤더 오값 → 400 / 1004")
    void invalidPlatformHeader() throws Exception {
        mockMvc.perform(get(URL)
                .header("X-Platform", "desktop")
                .param("platform", "ios")
                .param("client-version", "1.0.0"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value(1004));
    }
}
