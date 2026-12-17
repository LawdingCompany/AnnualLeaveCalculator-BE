package com.lawding.calculationlog.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import com.lawding.calculationlog.dto.CalculationLogRecord;
import com.lawding.calculationlog.entity.CalculationLog;
import com.lawding.calculationlog.entity.CalculationLogStatus;
import com.lawding.calculationlog.repository.CalculationLogRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;

@ExtendWith(MockitoExtension.class)
class CalculationLogServiceTest {

    @Mock
    private CalculationLogRepository calculationLogRepository;

    @InjectMocks
    private CalculationLogService calculationLogService;

    private CalculationLogRecord record() {
        return new CalculationLogRecord("trace-1", "web", 1, "2024-01-01", "2025-01-01", null,
            BigDecimal.valueOf(15.0), "{\"calculationType\":1}", "{\"calculationId\":\"trace-1\"}",
            32L);
    }

    @Test
    @DisplayName("저장 실패는 예외를 던지지 않는다 (계산 API 응답 보호)")
    void recordSwallowsSaveFailure() {
        given(calculationLogRepository.save(any(CalculationLog.class)))
            .willThrow(new DataAccessResourceFailureException("db down"));

        assertThatCode(() -> calculationLogService.record(CalculationLog.failure(record(), "boom")))
            .doesNotThrowAnyException();

        verify(calculationLogRepository).save(any(CalculationLog.class));
    }

    @Test
    @DisplayName("성공/실패 내역이 상태와 함께 저장된다")
    void recordPersistsStatusAndValues() {
        calculationLogService.record(CalculationLog.success(record()));
        calculationLogService.record(CalculationLog.failure(record(), "산정 방식을 찾을 수 없습니다"));

        ArgumentCaptor<CalculationLog> captor = ArgumentCaptor.forClass(CalculationLog.class);
        verify(calculationLogRepository, org.mockito.Mockito.times(2)).save(captor.capture());

        CalculationLog success = captor.getAllValues().get(0);
        assertThat(success.getStatus()).isEqualTo(CalculationLogStatus.SUCCESS);
        assertThat(success.getCalculationId()).isEqualTo("trace-1");
        assertThat(success.getPlatform()).isEqualTo("web");
        assertThat(success.getCalculationType()).isEqualTo(1);
        assertThat(success.getTotalLeaveDays()).isEqualByComparingTo("15.0");
        assertThat(success.getErrorMessage()).isNull();
        assertThat(success.getCreatedAt()).isNotNull();

        CalculationLog failure = captor.getAllValues().get(1);
        assertThat(failure.getStatus()).isEqualTo(CalculationLogStatus.FAIL);
        assertThat(failure.getErrorMessage()).isEqualTo("산정 방식을 찾을 수 없습니다");
    }
}
