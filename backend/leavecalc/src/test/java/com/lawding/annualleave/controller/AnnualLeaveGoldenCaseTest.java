package com.lawding.annualleave.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lawding.annualleave.holiday.HolidayCalendarStub;
import com.lawding.annualleave.service.AnnualLeaveCalculationService;
import com.lawding.annualleave.strategy.factory.CalculationStrategyFactory;
import com.lawding.calculationlog.service.CalculationLogService;
import com.lawding.global.alert.CalculationErrorAlerter;
import com.lawding.stats.service.DailyStatsService;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * Lambda 원본(로컬 실행) 결과를 그대로 기대값으로 삼는 골든 케이스 대조 테스트.
 * <p>
 * 기대값 출처: {@code oci/deploy/lambda-golden-cases-2026-12-17.json}
 * (Lambda 코드를 로컬에서 실제 실행해 만든 18케이스: 성공 15건 + 오류 3건)
 * <p>
 * 비교 규칙
 * <ul>
 *     <li>JSON 트리 비교 — 문자열(안내문 공백·줄바꿈)·배열 순서까지 일치해야 통과</li>
 *     <li>숫자는 {@code decimalValue()} 비교({@code 6.0} vs {@code 6} 같은 표기 차이 허용)</li>
 *     <li>{@code calculationId}는 값의 출처가 달라(Lambda=requestId, BE=traceId) 비교에서 제외</li>
 *     <li>오류 케이스는 400 + 평문 메시지 일치 여부만 비교(예외 클래스명은 패키지 이식으로 달라짐)</li>
 * </ul>
 */
class AnnualLeaveGoldenCaseTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String CALCULATION_ID = "calculationId";

    private final AnnualLeaveCalculationController controller = new AnnualLeaveCalculationController(
        new AnnualLeaveCalculationService(
            new CalculationStrategyFactory(HolidayCalendarStub.of2024())),
        org.mockito.Mockito.mock(CalculationLogService.class),
        org.mockito.Mockito.mock(DailyStatsService.class),
        org.mockito.Mockito.mock(CalculationErrorAlerter.class));

    @Test
    @DisplayName("Lambda 골든 18케이스와 100% 동일한 응답을 반환한다")
    void goldenCasesMatchLambdaResult() throws Exception {
        JsonNode cases = read("lambda-golden-cases-2026-12-17.json");
        JsonNode requests = read("lambda-golden-requests-2026-12-17.json");

        assertThat(cases.size()).isEqualTo(18);

        List<String> failures = new ArrayList<>();
        int checked = 0;

        Iterator<Map.Entry<String, JsonNode>> it = cases.fields();
        while (it.hasNext()) {
            Map.Entry<String, JsonNode> entry = it.next();
            String caseName = entry.getKey();
            JsonNode expected = entry.getValue();
            JsonNode request = requests.get(caseName);

            assertThat(request)
                .as("케이스 '%s'의 요청 본문이 정의되어 있어야 합니다", caseName)
                .isNotNull();
            checked++;

            ResponseEntity<String> response =
                controller.calculate("web", null, MAPPER.writeValueAsString(request));
            String body = response.getBody();

            try {
                if (expected.has("error")) {
                    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode(),
                        caseName + " — 오류 케이스는 400이어야 합니다");
                    assertEquals(normalizePackage(expected.get("message").asText()), body,
                        caseName + " — 오류 메시지(평문) 불일치");
                } else {
                    assertEquals(HttpStatus.OK, response.getStatusCode(),
                        caseName + " — 성공 케이스는 200이어야 합니다. body=" + body);
                    assertSameJson(expected, MAPPER.readTree(body), caseName);
                }
            } catch (AssertionError e) {
                failures.add(e.getMessage());
            }
        }

        assertEquals(18, checked, "골든 케이스 18건을 모두 대조해야 합니다");
        assertThat(failures).as("골든 케이스 불일치").isEmpty();
    }

    @Test
    @DisplayName("추가 골든 5케이스(에코 순서·중복·기간 밖·미지 필드·필수값 누락)도 Lambda와 동일하다")
    void extraGoldenCasesMatchLambdaResult() throws Exception {
        JsonNode cases = read("lambda-golden-cases-extra-2026-12-17.json");
        JsonNode requests = read("lambda-golden-requests-extra-2026-12-17.json");

        assertThat(cases.size()).isEqualTo(5);

        List<String> failures = new ArrayList<>();
        int checked = 0;

        Iterator<Map.Entry<String, JsonNode>> it = cases.fields();
        while (it.hasNext()) {
            Map.Entry<String, JsonNode> entry = it.next();
            String caseName = entry.getKey();
            JsonNode expected = entry.getValue();
            JsonNode request = requests.get(caseName);

            assertThat(request)
                .as("케이스 '%s'의 요청 본문이 정의되어 있어야 합니다", caseName)
                .isNotNull();
            checked++;

            ResponseEntity<String> response =
                controller.calculate("web", null, MAPPER.writeValueAsString(request));
            String body = response.getBody();

            try {
                if (expected.has("error")) {
                    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode(),
                        caseName + " — 오류 케이스는 400이어야 합니다");
                    assertEquals(normalizePackage(expected.get("message").asText()), body,
                        caseName + " — 오류 메시지(평문) 불일치");
                } else {
                    assertEquals(HttpStatus.OK, response.getStatusCode(),
                        caseName + " — 성공 케이스는 200이어야 합니다. body=" + body);
                    assertSameJson(expected, MAPPER.readTree(body), caseName);
                }
            } catch (AssertionError e) {
                failures.add(e.getMessage());
            }
        }

        assertEquals(5, checked, "추가 골든 5건을 모두 대조해야 합니다");
        assertThat(failures).as("추가 골든 케이스 불일치").isEmpty();
    }

    /**
     * 패키지 이식으로 달라지는 유일한 문자열 차이(예외 메시지에 찍히는 클래스 FQCN)를 맞춰 줍니다.
     */
    private String normalizePackage(String message) {
        return message.replace("com.lawding.leavecalc.", "com.lawding.annualleave.");
    }

    /** 트리 비교: 숫자는 decimal 비교, calculationId는 제외, 그 외는 정확히 일치 */
    private void assertSameJson(JsonNode expected, JsonNode actual, String path) {
        if (expected.isNumber() && actual.isNumber()) {
            assertEquals(0, expected.decimalValue().compareTo(actual.decimalValue()),
                path + " — 숫자 불일치: expected=" + expected + ", actual=" + actual);
            return;
        }
        if (expected.isObject()) {
            assertThat(actual.isObject()).as(path + " — 객체여야 합니다").isTrue();
            List<String> expectedFields = new ArrayList<>();
            expected.fieldNames().forEachRemaining(expectedFields::add);
            List<String> actualFields = new ArrayList<>();
            actual.fieldNames().forEachRemaining(actualFields::add);

            List<String> expectedCompared = expectedFields.stream()
                .filter(f -> !CALCULATION_ID.equals(f)).toList();
            List<String> actualCompared = actualFields.stream()
                .filter(f -> !CALCULATION_ID.equals(f)).toList();
            assertEquals(expectedCompared, actualCompared,
                path + " — 필드 구성/순서 불일치");

            for (String field : expectedCompared) {
                assertSameJson(expected.get(field), actual.get(field), path + "." + field);
            }
            return;
        }
        if (expected.isArray()) {
            assertThat(actual.isArray()).as(path + " — 배열이어야 합니다").isTrue();
            assertEquals(expected.size(), actual.size(), path + " — 배열 길이 불일치");
            for (int i = 0; i < expected.size(); i++) {
                assertSameJson(expected.get(i), actual.get(i), path + "[" + i + "]");
            }
            return;
        }
        assertEquals(expected, actual, path + " — 값 불일치");
    }

    private JsonNode read(String resource) throws Exception {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(resource)) {
            assertThat(in).as("테스트 리소스 %s 를 찾을 수 없습니다", resource).isNotNull();
            return MAPPER.readTree(in);
        }
    }
}
