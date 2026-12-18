package com.lawding.global.alert;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DiscordAlertNotifierTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Executor DIRECT = Runnable::run;

    private HttpServer server;
    private ExecutorService backgroundExecutor;

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
        if (backgroundExecutor != null) {
            backgroundExecutor.shutdownNow();
        }
    }

    private record Received(String method, String contentType, String body) {
    }

    private String startServer(int responseStatus, AtomicReference<Received> received, CountDownLatch latch)
        throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/webhook", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            received.set(new Received(
                exchange.getRequestMethod(),
                exchange.getRequestHeaders().getFirst("Content-Type"),
                body));
            exchange.sendResponseHeaders(responseStatus, -1);
            exchange.close();
            if (latch != null) {
                latch.countDown();
            }
        });
        server.start();
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/webhook";
    }

    private DiscordAlertNotifier notifier(String webhookUrl, Executor executor) {
        return new DiscordAlertNotifier(webhookUrl, executor, HttpClient.newHttpClient());
    }

    @Test
    @DisplayName("웹훅으로 POST 요청을 보낸다 — JSON content, Content-Type, 멘션 비활성화")
    void postsJsonPayload() throws Exception {
        AtomicReference<Received> received = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        String url = startServer(204, received, latch);

        notifier(url, DIRECT).send("🚨 테스트 알림");

        assertThat(latch.await(5, TimeUnit.SECONDS)).isTrue();
        Received request = received.get();
        assertThat(request.method()).isEqualTo("POST");
        assertThat(request.contentType()).startsWith("application/json");

        JsonNode json = MAPPER.readTree(request.body());
        assertThat(json.get("content").asText()).isEqualTo("🚨 테스트 알림");
        assertThat(json.get("allowed_mentions").get("parse").isArray()).isTrue();
        assertThat(json.get("allowed_mentions").get("parse")).isEmpty();
    }

    @Test
    @DisplayName("2000자를 넘는 메시지는 잘라서 보낸다")
    void truncatesLongContent() throws Exception {
        AtomicReference<Received> received = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        String url = startServer(204, received, latch);
        String longContent = "가".repeat(2500);

        notifier(url, DIRECT).send(longContent);

        assertThat(latch.await(5, TimeUnit.SECONDS)).isTrue();
        String content = MAPPER.readTree(received.get().body()).get("content").asText();
        assertThat(content.length()).isEqualTo(CalculationErrorAlertFormatter.MAX_CONTENT_LENGTH);
        assertThat(content).endsWith("...");
    }

    @Test
    @DisplayName("웹훅 URL 이 비어 있으면 아무것도 보내지 않고 조용히 넘어간다")
    void skipsWhenWebhookUrlBlank() {
        AtomicInteger calls = new AtomicInteger();
        Executor countingExecutor = command -> {
            calls.incrementAndGet();
            command.run();
        };

        assertThatCode(() -> notifier("", countingExecutor).send("메시지")).doesNotThrowAnyException();
        assertThatCode(() -> notifier("   ", countingExecutor).send("메시지")).doesNotThrowAnyException();
        assertThatCode(() -> notifier(null, countingExecutor).send("메시지")).doesNotThrowAnyException();
        assertThat(calls).hasValue(0);
    }

    @Test
    @DisplayName("Discord 가 실패 응답(500)을 줘도 예외를 던지지 않는다")
    void doesNotThrowOnErrorStatus() throws Exception {
        AtomicReference<Received> received = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        String url = startServer(500, received, latch);

        assertThatCode(() -> notifier(url, DIRECT).send("메시지")).doesNotThrowAnyException();
        assertThat(latch.await(5, TimeUnit.SECONDS)).isTrue();
    }

    @Test
    @DisplayName("웹훅 URL 형식이 잘못돼도 예외를 던지지 않는다")
    void doesNotThrowOnInvalidUrl() {
        assertThatCode(() -> notifier("not a valid url", DIRECT).send("메시지"))
            .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("실행기가 작업을 거절해도 예외를 던지지 않는다")
    void doesNotThrowWhenExecutorRejects() {
        Executor rejecting = command -> {
            throw new RejectedExecutionException("queue full");
        };

        assertThatCode(() -> notifier("http://127.0.0.1:1/webhook", rejecting).send("메시지"))
            .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("전송은 비동기로 처리되어 send() 가 응답을 기다리지 않는다")
    void sendDoesNotBlockCaller() throws Exception {
        CountDownLatch releaseServer = new CountDownLatch(1);
        CountDownLatch receivedLatch = new CountDownLatch(1);
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/webhook", exchange -> {
            exchange.getRequestBody().readAllBytes();
            try {
                releaseServer.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            receivedLatch.countDown();
        });
        server.start();
        String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/webhook";

        backgroundExecutor = Executors.newSingleThreadExecutor();
        DiscordAlertNotifier notifier = new DiscordAlertNotifier(
            url, backgroundExecutor, HttpClient.newHttpClient());

        long startedAt = System.nanoTime();
        notifier.send("비동기 테스트");
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);

        // 서버가 응답을 붙잡고 있어도 send() 는 바로 돌아와야 합니다.
        assertThat(elapsedMs).isLessThan(500L);
        releaseServer.countDown();
        assertThat(receivedLatch.await(5, TimeUnit.SECONDS)).isTrue();
    }
}
