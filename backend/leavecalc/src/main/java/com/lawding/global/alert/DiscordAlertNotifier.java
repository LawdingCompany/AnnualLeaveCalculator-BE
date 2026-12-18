package com.lawding.global.alert;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Discord 웹훅으로 알림 메시지를 비동기 전송합니다.
 * <p>
 * <ul>
 *     <li>{@code app.alert.discord.webhook-url}(환경변수 {@code DISCORD_WEBHOOK_URL})이 비어 있으면
 *         아무것도 보내지 않고 debug 로그만 남깁니다. 앱 부팅·계산 응답에는 영향을 주지 않습니다.</li>
 *     <li>전송은 {@code discordAlertExecutor} 스레드에서 처리해 계산 요청 응답이 지연되지 않습니다.</li>
 *     <li>전송 실패·예외는 warn 로그만 남기고 밖으로 던지지 않습니다.</li>
 *     <li>웹훅 URL 은 로그를 포함해 어디에도 출력하지 않습니다 (예외 메시지도 클래스 이름만 기록).</li>
 * </ul>
 */
@Slf4j
@Component
public class DiscordAlertNotifier {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(5);

    private final String webhookUrl;
    private final java.util.concurrent.Executor executor;
    private final HttpClient httpClient;

    @Autowired
    public DiscordAlertNotifier(
        @Value("${app.alert.discord.webhook-url:}") String webhookUrl,
        @Qualifier("discordAlertExecutor") java.util.concurrent.Executor executor
    ) {
        this(webhookUrl, executor, newHttpClient());
    }

    /** 테스트용 생성자 (HttpClient·Executor 주입) */
    DiscordAlertNotifier(String webhookUrl, java.util.concurrent.Executor executor, HttpClient httpClient) {
        this.webhookUrl = webhookUrl;
        this.executor = executor;
        this.httpClient = httpClient;
    }

    private static HttpClient newHttpClient() {
        return HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .build();
    }

    /**
     * 알림 메시지를 비동기로 보냅니다. 이 메서드는 예외를 던지지 않습니다.
     *
     * @param content Discord {@code content} 로 보낼 문자열 (2000자 초과 시 잘림)
     */
    public void send(String content) {
        if (webhookUrl == null || webhookUrl.isBlank()) {
            log.debug("[discord-alert] 웹훅 URL이 설정되지 않아 알림을 보내지 않습니다.");
            return;
        }
        if (content == null || content.isBlank()) {
            return;
        }
        try {
            executor.execute(() -> sendNow(content));
        } catch (Exception e) {
            // 큐 포화 등으로 예약에 실패해도 계산 요청 스레드에는 영향을 주지 않습니다.
            log.warn("[discord-alert] 알림 전송 예약 실패: {}", e.getClass().getSimpleName());
        }
    }

    void sendNow(String content) {
        try {
            URI uri = URI.create(webhookUrl.trim());
            String payload = MAPPER.writeValueAsString(Map.of(
                "content", CalculationErrorAlertFormatter.truncate(content, CalculationErrorAlertFormatter.MAX_CONTENT_LENGTH),
                // 예외 메시지에 사용자 입력이 섞여도 @everyone 같은 멘션이 울리지 않게 막습니다.
                "allowed_mentions", Map.of("parse", List.of())
            ));
            HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                .build();
            HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.warn("[discord-alert] Discord 웹훅 응답이 성공이 아닙니다: status={}", response.statusCode());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("[discord-alert] 알림 전송이 중단되었습니다.");
        } catch (Exception e) {
            // 웹훅 URL 이 예외 메시지에 섞여 로그로 새지 않도록 클래스 이름만 남깁니다.
            log.warn("[discord-alert] 알림 전송 실패: {}", e.getClass().getSimpleName());
        }
    }
}
