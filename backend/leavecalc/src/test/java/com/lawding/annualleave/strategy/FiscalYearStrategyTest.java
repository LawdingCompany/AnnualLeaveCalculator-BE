package com.lawding.annualleave.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.lawding.annualleave.domain.AnnualLeaveContext;
import com.lawding.annualleave.domain.CalculationType;
import com.lawding.annualleave.dto.AnnualLeaveResult;
import com.lawding.annualleave.domain.DatePeriod;
import com.lawding.annualleave.flow.FiscalYearFlow;
import java.time.LocalDate;
import java.time.MonthDay;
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
public class FiscalYearStrategyTest {


    @InjectMocks
    FiscalYearStrategy fiscalYearStrategy;

    private static final MonthDay FISCAL_YEAR_JAN_1 = MonthDay.of(1, 1);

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
        fiscalYearStrategy = new FiscalYearStrategy(new FiscalYearFlow(HolidayCalendarStub.of2024()));
    }

    @Nested
    @DisplayName("입사 1년 미만 – 월차 대상")
    class BeforeOneYear {

        @Test
        @DisplayName("개근 시 월차 5개 발생 - 2024.07.01 입사, 기준일 2024.12.31")
        void givenNoAbsence_whenBeforeOneYear_thenReturn5() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.FISCAL_YEAR)
                .hireDate(LocalDate.of(2024, 7, 1))
                .referenceDate(LocalDate.of(2024, 12, 31))
                .fiscalYear(FISCAL_YEAR_JAN_1)
                .nonWorkingPeriods(Map.of(2, List.of()))
                .companyHolidays(List.of())
                .build();

            // When
            AnnualLeaveResult result = fiscalYearStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(5, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("9월 중 5일 결근 시 월차 1개 차감 - 2024.07.01 입사, 기준일 2024.12.05")
        void givenAbsence5DaysInSeptember_whenBeforeOneYear_thenReturn4() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.FISCAL_YEAR)
                .hireDate(LocalDate.of(2024, 7, 1))
                .referenceDate(LocalDate.of(2024, 12, 5))
                .fiscalYear(FISCAL_YEAR_JAN_1)
                .nonWorkingPeriods(Map.of(2, List.of(
                    new DatePeriod(
                        LocalDate.of(2024, 9, 1),
                        LocalDate.of(2024, 9, 5)
                    )
                )))
                .companyHolidays(List.of())
                .build();

            // When
            AnnualLeaveResult result = fiscalYearStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(4, result.calculationDetail().getTotalLeaveDays());
        }


    }


    @Nested
    @DisplayName("산정기준일이 첫 정기 회계연도 이전인 경우")
    class BeforeFirstRegularFiscalYear {

        @Test
        @DisplayName("동일 회계연도 개근: 월차 5개 - 2024.07.01 입사, 기준일 2024.12.31")
        void givenNoAbsence_whenBeforeFirstFiscalYear_thenReturn5() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.FISCAL_YEAR)
                .hireDate(LocalDate.of(2024, 7, 1))
                .referenceDate(LocalDate.of(2024, 12, 31))
                .fiscalYear(FISCAL_YEAR_JAN_1)
                .nonWorkingPeriods(Map.of(2, List.of()))
                .companyHolidays(List.of())
                .build();

            // When
            AnnualLeaveResult result = fiscalYearStrategy.annualLeaveCalculate(context);
            // Then
            assertEquals(5, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("9월 결근 발생: 월차 4개 - 2024.07.01 입사, 기준일 2024.12.05, 결근 09.01~09.05")
        void givenAbsenceInSeptember_whenBeforeFirstFiscalYear_thenReturn4() {
            // Given
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.FISCAL_YEAR)
                .hireDate(LocalDate.of(2024, 7, 1))
                .referenceDate(LocalDate.of(2024, 12, 5))
                .fiscalYear(FISCAL_YEAR_JAN_1)
                .nonWorkingPeriods(Map.of(2, List.of(
                    new DatePeriod(
                        LocalDate.of(2024, 9, 1),
                        LocalDate.of(2024, 9, 5)
                    )
                )))
                .companyHolidays(List.of())
                .build();

            // When
            AnnualLeaveResult result = fiscalYearStrategy.annualLeaveCalculate(context);

            // Then
            assertEquals(4, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("회계연도 시작일 경계: 월차 6 + 비례연차 7.57 = 13.57 - 기준일 2025.01.01")
        void givenNoAbsence_whenOnFiscalYearBoundary_thenReturn13point57() {
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.FISCAL_YEAR)
                .hireDate(LocalDate.of(2024, 7, 1))
                .referenceDate(LocalDate.of(2025, 1, 1))
                .fiscalYear(FISCAL_YEAR_JAN_1)
                .nonWorkingPeriods(Map.of(2, List.of()))
                .companyHolidays(List.of())
                .build();

            AnnualLeaveResult result = fiscalYearStrategy.annualLeaveCalculate(context);

            assertEquals(13.57, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("만 1년 이전: 월차 12 + 비례연차 6.57 = 18.57 - 기준일 2025.06.30")
        void givenNoAbsence_whenBeforeOneYear_thenReturn18point57() {
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.FISCAL_YEAR)
                .hireDate(LocalDate.of(2024, 7, 1))
                .referenceDate(LocalDate.of(2025, 6, 30))
                .fiscalYear(FISCAL_YEAR_JAN_1)
                .nonWorkingPeriods(Map.of(2, List.of()))
                .companyHolidays(List.of())
                .build();

            AnnualLeaveResult result = fiscalYearStrategy.annualLeaveCalculate(context);
            assertEquals(18.57, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("만 1년 이전: 소정근로제외기간 포함 시 월차 + 비례연차 = 15.36 - 제외기간 2024.08.01~09.11")
        void givenExcludedPeriod_whenBeforeOneYear_thenReturn15point36() {
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.FISCAL_YEAR)
                .hireDate(LocalDate.of(2024, 7, 1))
                .referenceDate(LocalDate.of(2025, 6, 30))
                .fiscalYear(FISCAL_YEAR_JAN_1)
                .nonWorkingPeriods(Map.of(3, List.of(
                    new DatePeriod(LocalDate.of(2024, 8, 1), LocalDate.of(2024, 9, 11))
                )))
                .companyHolidays(List.of())
                .build();

            AnnualLeaveResult result = fiscalYearStrategy.annualLeaveCalculate(context);
            assertEquals(15.36, result.calculationDetail().getTotalLeaveDays());
        }
        @Test
        @DisplayName("만 1년 이전 AR 79.67%: 월차만 13개(월차 + 비례연차) 지급 - 결근 08.01~09.11")
        void givenAbsenceResultingInLowAR_whenBeforeOneYear_thenReturn13() {
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.FISCAL_YEAR)
                .hireDate(LocalDate.of(2024, 7, 1))
                .referenceDate(LocalDate.of(2025, 6, 30))
                .fiscalYear(FISCAL_YEAR_JAN_1)
                .nonWorkingPeriods(Map.of(2, List.of(
                    new DatePeriod(LocalDate.of(2024, 8, 1), LocalDate.of(2024, 9, 11))
                )))
                .companyHolidays(List.of())
                .build();

            AnnualLeaveResult result = fiscalYearStrategy.annualLeaveCalculate(context);
            assertEquals(13, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("만 1년 이후 첫 정기 회계연도 도래 전 비례연차 7.57개 발생 - 개근")
        void givenNoAbsence_whenAfterOneYearBeforeFirstFiscalYear_thenReturnProrated7point57() {
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.FISCAL_YEAR)
                .hireDate(LocalDate.of(2024, 7, 1))
                .referenceDate(LocalDate.of(2025, 10, 30))
                .fiscalYear(FISCAL_YEAR_JAN_1)
                .nonWorkingPeriods(Map.of(2, List.of()))
                .companyHolidays(List.of())
                .build();

            AnnualLeaveResult result = fiscalYearStrategy.annualLeaveCalculate(context);
            assertEquals(7.57, result.calculationDetail().getTotalLeaveDays());
        }

    }


    @Nested
    @DisplayName("산정기준일이 첫 정기 회계연도이거나 이후인 경우")
    class AfterFirstFiscalYear  {

        @Test
        @DisplayName("첫 회계연도 시작일(1/1)과 같음: 연차 15일 - 2024.01.01 입사, 기준일 2025.01.01")
        void givenHireDateSameAsFiscalYear_whenOnFirstFiscalYear_thenReturn15() {
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.FISCAL_YEAR)
                .hireDate(LocalDate.of(2024, 1, 1))
                .referenceDate(LocalDate.of(2025, 1, 1))
                .fiscalYear(FISCAL_YEAR_JAN_1)
                .nonWorkingPeriods(Map.of(2, List.of()))
                .companyHolidays(List.of())
                .build();

            AnnualLeaveResult result = fiscalYearStrategy.annualLeaveCalculate(context);

            assertEquals(15, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("3년차: 연차 16일 - 2024.02.01 입사, 기준일 2028.01.01")
        void given3YearsService_whenAfterFiscalYear_thenReturn16() {
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.FISCAL_YEAR)
                .hireDate(LocalDate.of(2024, 2, 1))
                .referenceDate(LocalDate.of(2028, 1, 1))
                .fiscalYear(FISCAL_YEAR_JAN_1)
                .nonWorkingPeriods(Map.of(2, List.of()))
                .companyHolidays(List.of())
                .build();

            AnnualLeaveResult result = fiscalYearStrategy.annualLeaveCalculate(context);

            assertEquals(16, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("3년차: 연차 16일 - 2024.01.01 입사, 기준일 2027.01.01")
        void given3YearsServiceFromJan_whenAfterFiscalYear_thenReturn16() {
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.FISCAL_YEAR)
                .hireDate(LocalDate.of(2024, 1, 1))
                .referenceDate(LocalDate.of(2027, 1, 1))
                .fiscalYear(FISCAL_YEAR_JAN_1)
                .nonWorkingPeriods(Map.of(2, List.of()))
                .companyHolidays(List.of())
                .build();

            AnnualLeaveResult result = fiscalYearStrategy.annualLeaveCalculate(context);

            assertEquals(16, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("23년차 최대 연차: 25일 - 2004.01.01 입사, 기준일 2027.01.01")
        void given23YearsService_whenMaxLeave_thenReturn25() {
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.FISCAL_YEAR)
                .hireDate(LocalDate.of(2004, 1, 1))
                .referenceDate(LocalDate.of(2027, 1, 1))
                .fiscalYear(FISCAL_YEAR_JAN_1)
                .nonWorkingPeriods(Map.of(2, List.of()))
                .companyHolidays(List.of())
                .build();

            AnnualLeaveResult result = fiscalYearStrategy.annualLeaveCalculate(context);

            assertEquals(25, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("AR 79.67% 경계: 월차 9개 - 결근 2024.06.01~08.12")
        void givenAbsenceResultingInAR79_whenAfterFiscalYear_thenReturn9() {
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.FISCAL_YEAR)
                .hireDate(LocalDate.of(2023, 1, 1))
                .referenceDate(LocalDate.of(2025, 7, 1))
                .fiscalYear(FISCAL_YEAR_JAN_1)
                .nonWorkingPeriods(Map.of(2, List.of(
                    new DatePeriod(LocalDate.of(2024, 6, 1), LocalDate.of(2024, 8, 12))
                )))
                .companyHolidays(List.of())
                .build();

            AnnualLeaveResult result = fiscalYearStrategy.annualLeaveCalculate(context);

            assertEquals(9, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("AR 80.08% 경계: 연차 15일 - 결근 2024.06.01~08.11")
        void givenAbsenceResultingInAR80_whenAfterFiscalYear_thenReturn15() {
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.FISCAL_YEAR)
                .hireDate(LocalDate.of(2023, 1, 1))
                .referenceDate(LocalDate.of(2025, 7, 1))
                .fiscalYear(FISCAL_YEAR_JAN_1)
                .nonWorkingPeriods(Map.of(2, List.of(
                    new DatePeriod(LocalDate.of(2024, 6, 1), LocalDate.of(2024, 8, 11))
                )))
                .companyHolidays(List.of())
                .build();

            AnnualLeaveResult result = fiscalYearStrategy.annualLeaveCalculate(context);

            assertEquals(15, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("결근 내 소정근로 제외일 1일 포함 → AR 80% 유지: 연차 15일")
        void givenAbsenceWithExcludedDay_whenARMaintained80_thenReturn15() {
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.FISCAL_YEAR)
                .hireDate(LocalDate.of(2023, 1, 1))
                .referenceDate(LocalDate.of(2025, 7, 1))
                .fiscalYear(FISCAL_YEAR_JAN_1)
                .nonWorkingPeriods(Map.of(
                    2, List.of(
                        new DatePeriod(LocalDate.of(2024, 6, 1), LocalDate.of(2024, 8, 12))
                    ),
                    3, List.of(
                        new DatePeriod(LocalDate.of(2024, 8, 9), LocalDate.of(2024, 8, 9))
                    )
                ))
                .companyHolidays(List.of())
                .build();

            AnnualLeaveResult result = fiscalYearStrategy.annualLeaveCalculate(context);

            assertEquals(15, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("결근 내 회사휴일 1일 포함 → AR 80% 유지: 연차 15일")
        void givenAbsenceWithCompanyHoliday_whenARMaintained80_thenReturn15() {
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.FISCAL_YEAR)
                .hireDate(LocalDate.of(2023, 1, 1))
                .referenceDate(LocalDate.of(2025, 7, 1))
                .fiscalYear(FISCAL_YEAR_JAN_1)
                .nonWorkingPeriods(Map.of(2, List.of(
                    new DatePeriod(LocalDate.of(2024, 6, 1), LocalDate.of(2024, 8, 12))
                )))
                .companyHolidays(List.of(LocalDate.of(2024, 8, 9)))
                .build();

            AnnualLeaveResult result = fiscalYearStrategy.annualLeaveCalculate(context);

            assertEquals(15, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("PWR 79.67% 경계: 비례연차만 11.96일 지급 - 제외기간 2024.06.01~08.12")
        void givenExcludedPeriodResultingInPWR79_whenAfterFiscalYear_thenReturn11point96() {
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.FISCAL_YEAR)
                .hireDate(LocalDate.of(2023, 1, 1))
                .referenceDate(LocalDate.of(2025, 7, 1))
                .fiscalYear(FISCAL_YEAR_JAN_1)
                .nonWorkingPeriods(Map.of(
                    2, List.of(),
                    3, List.of(
                        new DatePeriod(LocalDate.of(2024, 6, 1), LocalDate.of(2024, 8, 12))
                    )
                ))
                .companyHolidays(List.of())
                .build();

            AnnualLeaveResult result = fiscalYearStrategy.annualLeaveCalculate(context);
            assertEquals(11.96, result.calculationDetail().getTotalLeaveDays());
        }

        @Test
        @DisplayName("제외기간 내 회사휴일 1일 포함 → PWR 80% 유지: 연차 15일")
        void givenExcludedPeriodWithCompanyHoliday_whenPWRMaintained80_thenReturn15() {
            AnnualLeaveContext context = AnnualLeaveContext.builder()
                .calculationType(CalculationType.FISCAL_YEAR)
                .hireDate(LocalDate.of(2023, 1, 1))
                .referenceDate(LocalDate.of(2025, 7, 1))
                .fiscalYear(FISCAL_YEAR_JAN_1)
                .nonWorkingPeriods(Map.of(
                    2, List.of(),
                    3, List.of(
                        new DatePeriod(LocalDate.of(2024, 6, 1), LocalDate.of(2024, 8, 11))
                    )
                ))
                .companyHolidays(List.of(LocalDate.of(2024, 8, 9)))
                .build();

            AnnualLeaveResult result = fiscalYearStrategy.annualLeaveCalculate(context);

            assertEquals(15, result.calculationDetail().getTotalLeaveDays());
        }
    }

}
