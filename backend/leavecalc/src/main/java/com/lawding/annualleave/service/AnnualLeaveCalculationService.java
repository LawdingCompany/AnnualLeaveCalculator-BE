package com.lawding.annualleave.service;

import com.lawding.annualleave.domain.AnnualLeaveContext;
import com.lawding.annualleave.domain.flow.detail.CalculationDetail;
import com.lawding.annualleave.domain.flow.detail.MonthlyAndProratedDetail;
import com.lawding.annualleave.dto.AnnualLeaveResult;
import com.lawding.annualleave.dto.request.AnnualLeaveRequest;
import com.lawding.annualleave.mapper.AnnualLeaveMapper;
import com.lawding.annualleave.strategy.CalculationStrategy;
import com.lawding.annualleave.strategy.factory.CalculationStrategyFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 연차 계산 유스케이스 (Lambda 핸들러의 계산 파이프라인을 그대로 옮긴 서비스).
 * <p>
 * 1) 요청 DTO → 도메인 컨텍스트 {@code AnnualLeaveMapper.toContext}
 * 2) 산정방식별 전략 선택 {@code CalculationStrategyFactory}
 * 3) 계산 {@code strategy.annualLeaveCalculate}
 * 4) 응답 최소 검증(기존 롤오버 HTTP 클라이언트가 하던 검증을 그대로 이어받음)
 * <p>
 * 트랜잭션 없음(읽기 전용·순수 계산), 계산 로직은 Lambda와 100% 동일합니다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AnnualLeaveCalculationService {

    private final CalculationStrategyFactory calculationStrategyFactory;

    public AnnualLeaveResult calculate(AnnualLeaveRequest request) {
        AnnualLeaveContext context = AnnualLeaveMapper.toContext(request);
        CalculationStrategy strategy = calculationStrategyFactory.from(context);
        AnnualLeaveResult result = strategy.annualLeaveCalculate(context);
        validate(result);
        return result;
    }

    /**
     * 기존 {@code AnnualLeaveCalculationClient}가 HTTP 응답에 대해 하던 검증과 동일한 기준.
     * (상세 없음 / 사용기간 없음 → 이월 배치가 조용히 잘못된 잔액을 만들지 않도록 실패시킴)
     */
    private void validate(AnnualLeaveResult result) {
        CalculationDetail detail = result.calculationDetail();
        if (detail == null || !hasAvailablePeriod(detail)) {
            throw new IllegalStateException("Invalid annual leave calculation response");
        }
    }

    private boolean hasAvailablePeriod(CalculationDetail detail) {
        if (detail.getAvailablePeriod() != null) {
            return true;
        }
        if (detail instanceof MonthlyAndProratedDetail monthlyAndProrated) {
            return monthlyAndProrated.getMonthlyDetail() != null
                && monthlyAndProrated.getMonthlyDetail().getAvailablePeriod() != null
                && monthlyAndProrated.getProratedDetail() != null
                && monthlyAndProrated.getProratedDetail().getAvailablePeriod() != null;
        }
        return false;
    }
}
