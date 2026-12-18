package com.lawding.stats.filter;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.lawding.stats.service.DailyStatsService;
import jakarta.servlet.FilterChain;
import java.util.Collections;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * DailyActiveUserFilter — 인증된 사용자의 인증 API 요청에서만 CALENDAR_DAU 집계를 호출하는지 검증.
 */
class DailyActiveUserFilterTest {

    private final DailyStatsService dailyStatsService = mock(DailyStatsService.class);
    private final DailyActiveUserFilter filter = new DailyActiveUserFilter(dailyStatsService);
    private final FilterChain filterChain = mock(FilterChain.class);

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void authenticate(Long userId) {
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(userId, null, Collections.emptyList()));
    }

    @Test
    @DisplayName("인증된 사용자가 /calendar-events 호출 → userId + X-Platform 으로 집계 호출")
    void recordsAuthenticatedCalendarEventRequest() throws Exception {
        authenticate(42L);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/calendar-events");
        request.addHeader("X-Platform", "ios");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        verify(dailyStatsService).recordCalendarDau(42L, "ios");
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("/dashboard·/users 하위 경로도 집계 대상이다")
    void recordsDashboardAndUsersPaths() throws Exception {
        authenticate(7L);
        MockHttpServletRequest dashboard = new MockHttpServletRequest("GET", "/dashboard/summary");
        dashboard.addHeader("X-Platform", "android");
        filter.doFilter(dashboard, new MockHttpServletResponse(), filterChain);

        MockHttpServletRequest users = new MockHttpServletRequest("PATCH", "/users/nickname");
        users.addHeader("X-Platform", "web");
        filter.doFilter(users, new MockHttpServletResponse(), filterChain);

        verify(dailyStatsService).recordCalendarDau(7L, "android");
        verify(dailyStatsService).recordCalendarDau(7L, "web");
    }

    @Test
    @DisplayName("로그인하지 않은 요청은 집계하지 않고 그대로 통과시킨다")
    void skipsUnauthenticatedRequest() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/calendar-events");
        request.addHeader("X-Platform", "ios");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        verifyNoInteractions(dailyStatsService);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("인증 대상이 아닌 경로(/health, /stats)는 집계하지 않는다")
    void skipsNonTargetPaths() throws Exception {
        authenticate(42L);
        MockHttpServletRequest health = new MockHttpServletRequest("GET", "/health");
        health.addHeader("X-Platform", "web");
        filter.doFilter(health, new MockHttpServletResponse(), filterChain);

        MockHttpServletRequest stats = new MockHttpServletRequest("GET", "/stats");
        stats.addHeader("X-Platform", "web");
        filter.doFilter(stats, new MockHttpServletResponse(), filterChain);

        MockHttpServletRequest similar = new MockHttpServletRequest("GET", "/dashboardx");
        similar.addHeader("X-Platform", "web");
        filter.doFilter(similar, new MockHttpServletResponse(), filterChain);

        verifyNoInteractions(dailyStatsService);
    }

    @Test
    @DisplayName("principal 이 userId(Long) 가 아니면 집계하지 않는다")
    void skipsNonUserIdPrincipal() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken("anonymousUser", null, Collections.emptyList()));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/calendar-events");
        request.addHeader("X-Platform", "ios");

        filter.doFilter(request, new MockHttpServletResponse(), filterChain);

        verifyNoInteractions(dailyStatsService);
    }
}
