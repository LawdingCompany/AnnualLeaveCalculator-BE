# 연차 계산 API (`POST /annual-leaves/calculate`)

Lambda(`AnnualLeaveCalculator_prod`)에서 BE 안으로 이식한 연차 계산 엔드포인트입니다.
계산 로직·응답 스펙은 Lambda 원본과 동일하며, 근거는 `oci/deploy/Lambda-BE-통합계획서-2026-12-17.md`입니다.

## 경로·호출 경로

| 구간 | 동작 |
|---|---|
| FE → nginx (`api.lawding.net`) | `POST /annual-leaves/calculate` (+ `X-Platform`) |
| nginx | `X-Internal-Auth` 시크릿 주입 후 `127.0.0.1:8080/annual-leaves/calculate` 로 프록시 (프리픽스 제거 없음) |
| BE | `AnnualLeaveCalculationController` (`permitAll`, 인증 불필요) |

- `X-Platform: web|ios|android` **필수** (`PlatformHeaderFilter`가 검사, 누락 1003 / 잘못된 값 1004 — JSON 에러)
- `X-Internal-Auth`는 nginx가 주입합니다. 외부에서 직접 8080을 호출할 때는 prod에서 403입니다.

## 요청

```json
{
  "calculationType": 1,
  "hireDate": "2024-01-01",
  "referenceDate": "2025-01-01",
  "fiscalYear": "01-01",
  "nonWorkingPeriods": [{ "type": 2, "startDate": "2024-06-01", "endDate": "2024-08-12" }],
  "companyHolidays": ["2024-08-14"]
}
```

| 필드 | 필수 | 비고 |
|---|---|---|
| `calculationType` | ✔ | 1=입사일, 2=회계연도. 그 외 → 400 |
| `hireDate` / `referenceDate` | ✔(실질) | `YYYY-MM-DD`. null이면 400 `text`(NPE 메시지 그대로) |
| `fiscalYear` | type=2일 때 | `MM-dd` |
| `nonWorkingPeriods[].type` | 선택 | 1=출근간주(설명만), 2=결근, 3=소정근로제외 |
| `companyHolidays` | 선택 | `YYYY-MM-DD` 목록 |

## 응답 (200)

`@JsonInclude(NON_EMPTY)` — null·빈 값 필드는 아예 나오지 않습니다.

- `calculationId`: 요청 추적 ID. BE에서는 `ApiRequestLoggingFilter`의 traceId(=`X-Trace-Id` 응답 헤더)를 그대로 씁니다.
- `leaveType`: `MONTHLY` | `ANNUAL` | `PRORATED` | `MONTHLY_AND_PRORATED`
- `calculationDetail`: 유형별로 필드가 다릅니다(계획서 §5.2 표).
  - 반올림: 비율은 scale 2 **DOWN**, 일수는 scale 2 **UP**, 월차는 **월별** 반올림 후 합산.
- `explanations`, `nonWorkingExplanations`: 사용자 안내문(문구·줄바꿈까지 원본 유지).

## 오류

| 상황 | 응답 |
|---|---|
| 계산 실패(모든 예외) | **400 + 평문 메시지** (`Content-Type` 없음에 준함) — Lambda와 동일 |
| `X-Platform` 누락/값 오류 | 400 + JSON `{code:1003/1004}` (BE 공통 필터 정책) |
| `X-Internal-Auth` 없음 | 403 (BE 공통 필터 정책, nginx 경유 시 주입됨) |

FE는 상태코드만 보므로(본문 미사용) 사용자 화면에는 영향이 없습니다.

## 공휴일

- `HolidayCalendarCache`가 기동 시 PostgreSQL `holidays` 테이블을 1회 적재합니다(현재 225건, 2016~2027).
- **0건이면 기동 실패(fail-fast)** — 공휴일 없이 계산되면 소정근로일이 부풀어 조용히 틀린 값이 나가기 때문입니다.
- 적재 후 갱신은 `reload()` 호출(스케줄/관리자)로만 됩니다. 공휴일 추가 시 재배포 또는 `reload()` 필요.

## 이월 배치 연동

`LeaveBalanceRolloverService`는 `AnnualLeaveCalculator`(구 `AnnualLeaveCalculationClient`)를 통해
같은 애플리케이션의 `AnnualLeaveCalculationService`를 직접 호출합니다. HTTP 자기호출은 제거되었습니다.
`leave_grants.source_key`는 요청마다 새 UUID(`{uuid}:MONTHLY` / `{uuid}:PRORATED`)입니다.

## 검증

- Lambda 단위 테스트 49개 이관 + 골든 23케이스(Lambda 원본 로컬 실행 결과) 대조:
  `src/test/java/com/lawding/annualleave/controller/AnnualLeaveGoldenCaseTest.java`
- 기대값: `src/test/resources/lambda-golden-cases*-2026-12-17.json`
