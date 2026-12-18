package com.lawding.global.alert;

import com.lawding.annualleave.dto.request.AnnualLeaveRequest;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 연차 계산 시스템 오류를 Discord 알림 메시지로 만들어 {@link DiscordAlertNotifier} 로 넘깁니다.
 * <p>
 * 알림 생성·전송 과정의 어떤 문제도 계산 요청 응답에 영향을 주지 않도록 예외를 모두 여기서 삼킵니다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CalculationErrorAlerter {

    private final DiscordAlertNotifier notifier;

    public void alert(
        Exception error,
        AnnualLeaveRequest request,
        String requestId,
        String platform,
        long elapsedMs
    ) {
        try {
            CalculationErrorAlert alert = toAlert(error, request, requestId, platform, elapsedMs);
            notifier.send(CalculationErrorAlertFormatter.format(alert));
        } catch (Exception e) {
            log.warn("[discord-alert] 알림 메시지 생성 실패: {}", e.getClass().getSimpleName());
        }
    }

    CalculationErrorAlert toAlert(
        Exception error,
        AnnualLeaveRequest request,
        String requestId,
        String platform,
        long elapsedMs
    ) {
        return new CalculationErrorAlert(
            Instant.now(),
            requestId,
            platform,
            request == null ? null : request.getCalculationType(),
            request == null ? null : request.getHireDate(),
            request == null ? null : request.getReferenceDate(),
            request == null ? null : request.getFiscalYear(),
            error == null ? null : error.getClass().getName(),
            error == null ? null : error.getMessage(),
            topFrame(error),
            elapsedMs
        );
    }

    private String topFrame(Throwable error) {
        if (error == null) {
            return "unknown";
        }
        StackTraceElement[] stackTrace = error.getStackTrace();
        if (stackTrace == null || stackTrace.length == 0) {
            return "unknown";
        }
        StackTraceElement top = stackTrace[0];
        String file = top.getFileName() == null ? "Unknown Source" : top.getFileName();
        return top.getClassName() + "." + top.getMethodName() + "(" + file + ":" + top.getLineNumber() + ")";
    }
}
