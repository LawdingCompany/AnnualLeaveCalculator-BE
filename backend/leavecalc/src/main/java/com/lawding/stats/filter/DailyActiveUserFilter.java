package com.lawding.stats.filter;

import com.lawding.global.filter.PlatformHeaderFilter;
import com.lawding.stats.service.DailyStatsService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 캘린더 DAU 집계 필터.
 * <p>
 * Spring Security 필터 체인에서 {@code JwtAuthenticationFilter} <b>뒤</b>에 등록되어,
 * 로그인 사용자({@code SecurityContextHolder} 의 principal = userId)가 인증 API
 * ({@code /calendar-events/**}, {@code /dashboard/**}, {@code /users/**})를 호출할 때
 * {@link DailyStatsService#recordCalendarDau(Long, String)} 를 호출합니다.
 * <p>
 * 중복 방지(하루 1회)는 {@code daily_active_users} 의 PK + {@code ON CONFLICT DO NOTHING} 이 담당하고,
 * 집계 실패는 {@link DailyStatsService} 가 삼키므로 요청 처리는 항상 계속됩니다.
 * <p>
 * Servlet 필터로 자동 등록되지 않도록 {@code @Component} 를 붙이지 않고 SecurityConfig 에서 직접 생성합니다.
 */
@RequiredArgsConstructor
public class DailyActiveUserFilter extends OncePerRequestFilter {

    private static final List<String> TARGET_PREFIXES = List.of(
        "/calendar-events", "/dashboard", "/users"
    );

    private final DailyStatsService dailyStatsService;

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        Long userId = authenticatedUserId();
        if (userId != null && isTargetPath(request)) {
            dailyStatsService.recordCalendarDau(
                userId, request.getHeader(PlatformHeaderFilter.PLATFORM_HEADER));
        }
        filterChain.doFilter(request, response);
    }

    private Long authenticatedUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        Object principal = authentication.getPrincipal();
        return (principal instanceof Long userId) ? userId : null;
    }

    private boolean isTargetPath(HttpServletRequest request) {
        String path = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isBlank() && path.startsWith(contextPath)) {
            path = path.substring(contextPath.length());
        }
        for (String prefix : TARGET_PREFIXES) {
            if (path.equals(prefix) || path.startsWith(prefix + "/")) {
                return true;
            }
        }
        return false;
    }
}
