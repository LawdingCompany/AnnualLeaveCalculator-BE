package com.lawding.annualleave.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.lawding.annualleave.domain.AnnualLeaveContext;
import com.lawding.annualleave.domain.CalculationType;
import com.lawding.annualleave.dto.AnnualLeaveResult;
import com.lawding.annualleave.domain.DatePeriod;
import com.lawding.annualleave.flow.HireDateFlow;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import com.lawding.annualleave.holiday.HolidayCalendarStub;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class HireDateStrategyTest {

    @InjectMocks
    HireDateStrategy hireDateStrategy;

    private static List<LocalDate> getHolidayList() {
        return List.of(
            LocalDate.of(2024, 1, 1),
            LocalDate.of(2024, 2, 9),
            LocalDate.of(2024, 2, 10),
            LocalDate.of(2024, 2, 11),
            LocalDate.of(2024, 2, 12),
            LocalDate.of(2024, 3, 1),
            LocalDate.of(2024, 4, 10),
            LocalDate.of(2024, 5, 5),
            LocalDate.of(2024, 5, 6),
            LocalDate.of(2024, 5, 15),
            LocalDate.of(2024, 6, 6),
            LocalDate.of(2024, 8, 15),
            LocalDate.of(2024, 9, 16),
            LocalDate.of(2024, 9, 17),
            LocalDate.of(2024, 9, 18),
            LocalDate.of(2024, 10, 1),
            LocalDate.of(2024, 10, 3),
            LocalDate.of(2024, 10, 9),
            LocalDate.of(2024, 12, 25)
        );
    }

    @BeforeEach
    void setUp() throws Exception {
        hireDateStrategy = new HireDateStrategy(new HireDateFlow(HolidayCalendarStub.of2024()));
    }

    @Nested
    @DisplayName("입사 1년 미만 – 월차 대상")
    class BeforeOneYear {

        @Test
        @DisplayName("[일반] 6개월 개근 시 6개 발생 - 2024.07.01 입사, 기준일 2025.01.01")
        void givenNoAbsence_when6Months_thenReturn6() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.HIRE_DATE)
                .hireDate(LocalDate.of(2024, 7, 1))
                .referenceDate(LocalDate.of(2025, 1, 1))
                .nonWorkingPeriods(Map.of())
                .companyHolidays(List.of())
                .build();

            // When
            AnnualLeaveResult result = hireDateStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(6, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("[경계값] 6개월 - 1일 시 5개 발생 - 2024.07.01 입사, 기준일 2024.12.31")
        void givenNoAbsence_when6MonthsMinus1Day_thenReturn5() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.HIRE_DATE)
                .hireDate(LocalDate.of(2024, 7, 1))
                .referenceDate(LocalDate.of(2024, 12, 31))
                .nonWorkingPeriods(Map.of())
                .companyHolidays(List.of())
                .build();

            // When
            AnnualLeaveResult result = hireDateStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(5, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("[최대값] 만 1년 직전 월차 최대 11개 - 2024.07.01 입사, 기준일 2025.06.10")
        void givenNoAbsence_whenMaxMonthly_thenReturn11() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.HIRE_DATE)

                .hireDate(LocalDate.of(2024, 7, 1))
                .referenceDate(LocalDate.of(2025, 6, 10))
                .nonWorkingPeriods(Map.of())
                .companyHolidays(List.of())
                .build();

            // When
            AnnualLeaveResult result = hireDateStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(11, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("[복합] 한 달 결근 발생 시 월차 1개 차감, 5개 발생 - 2024.07.01 입사, 결근 08.02~08.08")
        void givenOneMonthAbsence_thenReturn5() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.HIRE_DATE)
                .hireDate(LocalDate.of(2024, 7, 1))
                .referenceDate(LocalDate.of(2025, 1, 1))
                .nonWorkingPeriods(Map.of(2, List.of(
                    new DatePeriod(LocalDate.of(2024, 8, 2),
                        LocalDate.of(2024, 8, 8))
                )))
                .companyHolidays(List.of())
                .build();

            // When
            AnnualLeaveResult result = hireDateStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(5, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("[예외 무시] 결근일이 주말/공휴일인 경우 차감 없음 - 2024.07.01 입사, 결근 8/3~8/4(주말), 8/15(공휴일)")
        void givenAbsenceOnHoliday_thenReturn6() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.HIRE_DATE)
                .hireDate(LocalDate.of(2024, 7, 1))
                .referenceDate(LocalDate.of(2025, 1, 1))
                .nonWorkingPeriods(Map.of(2, List.of(
                    new DatePeriod(LocalDate.of(2024, 8, 3),
                        LocalDate.of(2024, 8, 4)), // 주말
                    new DatePeriod(LocalDate.of(2024, 8, 15),
                        LocalDate.of(2024, 8, 15)) // 광복절
                )))
                .companyHolidays(List.of())
                .build();

            // When
            AnnualLeaveResult result = hireDateStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(6, result.calculationDetail().getTotalLeaveDays());
        }
    }

    @Nested
    @DisplayName("입사 1년 이상 – 연차 대상")
    class AfterOneYear {

        @Test
        @DisplayName("[최소값] 1년차(개근) 연차 15일 발생 - 2024.01.01 입사, 기준일 2025.01.01")
        void given1YearService_thenReturn15() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.HIRE_DATE)
                .hireDate(LocalDate.of(2024, 1, 1))
                .referenceDate(LocalDate.of(2025, 1, 1))
                .nonWorkingPeriods(Map.of())
                .companyHolidays(List.of())
                .build();

            // When
            AnnualLeaveResult result = hireDateStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(15, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("[일반] 3년차 가산 연차 포함 16일 - 2024.01.01 입사, 기준일 2027.01.01")
        void given3YearsService_thenReturn16() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.HIRE_DATE)
                .hireDate(LocalDate.of(2024, 1, 1))
                .referenceDate(LocalDate.of(2027, 1, 1))
                .nonWorkingPeriods(Map.of())
                .companyHolidays(List.of())
                .build();

            // When
            AnnualLeaveResult result = hireDateStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(16, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("[최대값] 23년차 연차 상한 25일 발생 - 2001.01.01 입사, 기준일 2024.01.01")
        void given23YearsService_thenReturn25() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.HIRE_DATE)
                .hireDate(LocalDate.of(2001, 1, 1))
                .referenceDate(LocalDate.of(2024, 1, 1))
                .nonWorkingPeriods(Map.of())
                .companyHolidays(List.of())
                .build();

            // When
            AnnualLeaveResult result = hireDateStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(25, result.calculationDetail().getTotalLeaveDays());
        }
    }

    @Nested
    @DisplayName("출근율(AR) 80% 경계 테스트")
    class AttendanceRateBoundary {

        @Test
        @DisplayName("[경계값] 출근율 80% 미달(79.67%): 월차 9개 발생 - 2023.01.01 입사, 기준일 2025.01.01, 결근 73일")
        void givenAbsence73Days_whenARBelow80_thenReturn9() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.HIRE_DATE)
                .hireDate(LocalDate.of(2023, 1, 1))
                .referenceDate(LocalDate.of(2025, 1, 1))
                .nonWorkingPeriods(Map.of(2, List.of(
                    new DatePeriod(LocalDate.of(2024, 6, 1),
                        LocalDate.of(2024, 8, 12)) // 73일
                )))
                .companyHolidays(List.of())
                .build();

            // When
            AnnualLeaveResult result = hireDateStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(9, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("[중복] 중복 결근 기간 적용 (73일): 월차 9개 발생(79.67%) - 결근 06.01~07.29, 07.01~08.12")
        void givenOverlappingAbsence_thenReturn9() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.HIRE_DATE)
                .hireDate(LocalDate.of(2023, 1, 1))
                .referenceDate(LocalDate.of(2025, 1, 1))
                .nonWorkingPeriods(Map.of(2, List.of(
                    new DatePeriod(LocalDate.of(2024, 6, 1),
                        LocalDate.of(2024, 7, 29)),
                    new DatePeriod(LocalDate.of(2024, 7, 1),
                        LocalDate.of(2024, 8, 12))
                )))
                .companyHolidays(List.of())
                .build();

            // When
            AnnualLeaveResult result = hireDateStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(9, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("[경계값] 결근 기간 외 회사 휴일 포함 (영향 없음): 월차 9개 발생 - 결근 06.01~08.12, 회사휴일 08.14")
        void givenHolidayOutsideAbsence_thenReturn9() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.HIRE_DATE)
                .hireDate(LocalDate.of(2023, 1, 1))
                .referenceDate(LocalDate.of(2025, 1, 1))
                .nonWorkingPeriods(Map.of(2, List.of(
                    new DatePeriod(LocalDate.of(2024, 6, 1),
                        LocalDate.of(2024, 8, 12))
                )))
                .companyHolidays(List.of(LocalDate.of(2024, 8, 14)))
                .build();

            // When
            AnnualLeaveResult result = hireDateStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(9, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("[경계값] 기간 외 주말 포함 시 무시: 월차 9개 발생 - 결근 06.01~08.12, 회사휴일 08.14, 08.17(토)")
        void givenWeekendOutsideAbsence_thenReturn9() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.HIRE_DATE)
                .hireDate(LocalDate.of(2023, 1, 1))
                .referenceDate(LocalDate.of(2025, 1, 1))
                .nonWorkingPeriods(Map.of(2, List.of(
                    new DatePeriod(LocalDate.of(2024, 6, 1),
                        LocalDate.of(2024, 8, 12))
                )))
                .companyHolidays(List.of(LocalDate.of(2024, 8, 14),
                    LocalDate.of(2024, 8, 17)))
                .build();

            // When
            AnnualLeaveResult result = hireDateStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(9, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("[경계값] 기간 내 소정근로제외기간 포함 (AR 80% 유지): 연차 15개 발생 - 결근 06.01~08.12, 제외기간 08.08")
        void givenExclusionInsideAbsence_thenReturn15() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.HIRE_DATE)
                .hireDate(LocalDate.of(2023, 1, 1))
                .referenceDate(LocalDate.of(2025, 1, 1))
                .nonWorkingPeriods(Map.of(
                    2, List.of(new DatePeriod(LocalDate.of(2024, 6, 1), LocalDate.of(2024, 8, 12))),
                    3, List.of(new DatePeriod(LocalDate.of(2024, 8, 8), LocalDate.of(2024, 8, 8)))
                    // 제외기간
                ))
                .companyHolidays(List.of())
                .build();

            // When
            AnnualLeaveResult result = hireDateStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(15, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("[경계값] 기간 내 회사 휴일 포함 (AR 80% 유지): 연차 15개 발생 - 결근 06.01~08.12, 회사휴일 08.01")
        void givenCompanyHolidayInsideAbsence_thenReturn15() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.HIRE_DATE)
                .hireDate(LocalDate.of(2023, 1, 1))
                .referenceDate(LocalDate.of(2025, 1, 1))
                .nonWorkingPeriods(Map.of(2, List.of(
                    new DatePeriod(LocalDate.of(2024, 6, 1), LocalDate.of(2024, 8, 12))
                )))
                .companyHolidays(List.of(LocalDate.of(2024, 8, 1)))
                .build();

            // When
            AnnualLeaveResult result = hireDateStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(15, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("[예외무시] 기간 내 주말 포함 적용해도 출근율 80% 그대로 유지: 연차 15개 발생 - 결근 06.01~08.12, 회사휴일 08.01, 08.03(토)")
        void givenWeekendInsideAbsence_thenReturn15() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.HIRE_DATE)
                .hireDate(LocalDate.of(2023, 1, 1))
                .referenceDate(LocalDate.of(2025, 1, 1))
                .nonWorkingPeriods(Map.of(2, List.of(
                    new DatePeriod(LocalDate.of(2024, 6, 1), LocalDate.of(2024, 8, 12))
                )))
                .companyHolidays(List.of(LocalDate.of(2024, 8, 1), LocalDate.of(2024, 8, 3)))
                .build();

            // When
            AnnualLeaveResult result = hireDateStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(15, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("[경계값] 회사휴일이 공휴일인 경우 AR(79.67%) : 월차 9개 발생 - 결근 06.01~08.12, 회사휴일 06.06(공휴일 중복)")
        void givenLegalHolidayInsideAbsence_thenReturn15() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.HIRE_DATE)
                .hireDate(LocalDate.of(2023, 1, 1))
                .referenceDate(LocalDate.of(2025, 1, 1))
                .nonWorkingPeriods(Map.of(2, List.of(
                    new DatePeriod(LocalDate.of(2024, 6, 1),
                        LocalDate.of(2024, 8, 12))
                )))
                .companyHolidays(List.of(LocalDate.of(2024, 6, 6))) // 6/6(현충일)은 HolidayCache에 있음
                .build();

            // When
            AnnualLeaveResult result = hireDateStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(9, result.calculationDetail().getTotalLeaveDays());
        }
    }

    @Nested
    @DisplayName("소정근로비율(PWR) 80% 경계 테스트")
    class PrescribedWorkingRateBoundary {

        @Test
        @DisplayName("[경계값][최소값] PWR 79.67% 비례 삭감: 11.96일 발생 - 2024.01.01 입사, 제외 06.01~08.12")
        void givenPWRBelow80_when1stYear_thenReturn11point96() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.HIRE_DATE)
                .hireDate(LocalDate.of(2024, 1, 1))
                .referenceDate(LocalDate.of(2025, 1, 1))
                .nonWorkingPeriods(Map.of(3, List.of(
                    new DatePeriod(LocalDate.of(2024, 6, 1), LocalDate.of(2024, 8, 12))
                )))
                .companyHolidays(List.of())
                .build();

            // When
            AnnualLeaveResult result = hireDateStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(11.96, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("[일반][경계값] 3년차 PWR 79.67% 비례 삭감: 12.75일 발생 - 2022.01.01 입사, 제외 06.01~08.12")
        void givenPWRBelow80_when3rdYear_thenReturn12point75() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.HIRE_DATE)
                .hireDate(LocalDate.of(2022, 1, 1))
                .referenceDate(LocalDate.of(2025, 1, 1))
                .nonWorkingPeriods(Map.of(3, List.of(
                    new DatePeriod(LocalDate.of(2024, 6, 1), LocalDate.of(2024, 8, 12))
                )))
                .companyHolidays(List.of())
                .build();

            // When
            AnnualLeaveResult result = hireDateStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(12.75, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("[최대값] 23년차 PWR 79.67% 비례 삭감: 19.92일 발생 - 2002.01.01 입사, 제외 06.01~08.12")
        void givenPWRBelow80_when23rdYear_thenReturn19point92() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.HIRE_DATE)
                .hireDate(LocalDate.of(2002, 1, 1))
                .referenceDate(LocalDate.of(2025, 1, 1))
                .nonWorkingPeriods(Map.of(3, List.of(
                    new DatePeriod(LocalDate.of(2024, 6, 1), LocalDate.of(2024, 8, 12))
                )))
                .companyHolidays(List.of())
                .build();

            // When
            AnnualLeaveResult result = hireDateStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(19.92, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("[중복] 중복 제외 기간 비례 삭감: 11.96일 발생 - 제외 06.01~07.29, 07.01~08.12")
        void givenOverlappingExclusion_thenReturn11point96() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.HIRE_DATE)
                .hireDate(LocalDate.of(2024, 1, 1))
                .referenceDate(LocalDate.of(2025, 1, 1))
                .nonWorkingPeriods(Map.of(3, List.of(
                    new DatePeriod(LocalDate.of(2024, 6, 1), LocalDate.of(2024, 7, 29)),
                    new DatePeriod(LocalDate.of(2024, 7, 1), LocalDate.of(2024, 8, 12))
                )))
                .companyHolidays(List.of())
                .build();

            // When
            AnnualLeaveResult result = hireDateStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(11.96, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("[경계값] 제외 기간 외 회사 휴일 포함 (PWR 79.59%): 11.9일 발생 - 제외 06.01~08.12, 회사휴일 08.14")
        void givenHolidayOutsideExclusion_thenReturn11point9() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.HIRE_DATE)
                .hireDate(LocalDate.of(2024, 1, 1))
                .referenceDate(LocalDate.of(2025, 1, 1))
                .nonWorkingPeriods(Map.of(3, List.of(
                    new DatePeriod(LocalDate.of(2024, 6, 1), LocalDate.of(2024, 8, 12))
                )))
                .companyHolidays(List.of(LocalDate.of(2024, 8, 14)))
                .build();

            // When
            AnnualLeaveResult result = hireDateStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(11.9, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("[예외무시] 제외 기간 외 회사 휴일(주말 포함): 11.9일 발생 - 제외 06.01~08.12, 회사휴일 08.14, 08.17(토)")
        void givenWeekendOutsideExclusion_thenReturn11point9() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.HIRE_DATE)
                .hireDate(LocalDate.of(2024, 1, 1))
                .referenceDate(LocalDate.of(2025, 1, 1))
                .nonWorkingPeriods(Map.of(3, List.of(
                    new DatePeriod(LocalDate.of(2024, 6, 1), LocalDate.of(2024, 8, 12))
                )))
                .companyHolidays(List.of(LocalDate.of(2024, 8, 14), LocalDate.of(2024, 8, 17)))
                .build();

            // When
            AnnualLeaveResult result = hireDateStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(11.9, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("[예외무시] 제외 기간 외 회사 휴일(공휴일 포함): 11.9일 발생 - 제외 06.01~08.12, 회사휴일 08.14, 08.15(공휴일)")
        void givenLegalHolidayOutsideExclusion_thenReturn11point9() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.HIRE_DATE)
                .hireDate(LocalDate.of(2024, 1, 1))
                .referenceDate(LocalDate.of(2025, 1, 1))
                .nonWorkingPeriods(Map.of(3, List.of(
                    new DatePeriod(LocalDate.of(2024, 6, 1), LocalDate.of(2024, 8, 12))
                )))
                .companyHolidays(List.of(LocalDate.of(2024, 8, 14),
                    LocalDate.of(2024, 8, 15))) // 8/15은 HolidayCache 자동 반영 가정
                .build();

            // When
            AnnualLeaveResult result = hireDateStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(11.9, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("[일반] 제외기간 내 회사휴일 포함으로 PWR 79.67%(첫번째 케이스랑 동일), 11.96일 비례 삭감 - 제외기간 06.01~08.12, 회사휴일 08.01")
        void givenExclusionWithCompanyHoliday_BelowPWR80_thenReturn11point96() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.HIRE_DATE)
                .hireDate(LocalDate.of(2024, 1, 1))
                .referenceDate(LocalDate.of(2025, 1, 1))
                .nonWorkingPeriods(Map.of(
                    3, List.of(new DatePeriod(LocalDate.of(2024, 6, 1), LocalDate.of(2024, 8, 12)))
                ))
                .companyHolidays(List.of(LocalDate.of(2024, 8, 1)))
                .build();

            // When
            AnnualLeaveResult result = hireDateStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(11.96, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("[일반][예외무시] 제외 기간 내 주말 포함 (PWR 80% 만족): 15개 발생 - 제외 06.01~08.11, 회사휴일 08.01, 08.03(토)")
        void givenWeekendInsideExclusion_thenReturn15() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.HIRE_DATE)
                .hireDate(LocalDate.of(2024, 1, 1))
                .referenceDate(LocalDate.of(2025, 1, 1))
                .nonWorkingPeriods(Map.of(3, List.of(
                    new DatePeriod(LocalDate.of(2024, 6, 1), LocalDate.of(2024, 8, 11))
                )))
                .companyHolidays(List.of(LocalDate.of(2024, 8, 1), LocalDate.of(2024, 8, 3)))
                .build();

            // When
            AnnualLeaveResult result = hireDateStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(15, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("[일반][예외무시] 제외 기간 내 법정공휴일 포함 (PWR 80% 만족): 15개 발생 - 제외 06.01~08.11, 회사휴일 06.06, 08.01")
        void givenLegalHolidayInsideExclusion_thenReturn15() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.HIRE_DATE)
                .hireDate(LocalDate.of(2024, 1, 1))
                .referenceDate(LocalDate.of(2025, 1, 1))
                .nonWorkingPeriods(Map.of(3, List.of(
                    new DatePeriod(LocalDate.of(2024, 6, 1), LocalDate.of(2024, 8, 11))
                )))
                .companyHolidays(List.of(LocalDate.of(2024, 8, 1),
                    LocalDate.of(2024, 6, 6))) // 6/6(현충일)은 HolidayCache에 존재
                .build();

            // When
            AnnualLeaveResult result = hireDateStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(15, result.calculationDetail().getTotalLeaveDays());
        }
    }
}