package com.lawding.calculationlog.service;

import com.lawding.calculationlog.dto.CalculationLogSearchCondition;
import com.lawding.calculationlog.entity.CalculationLog;
import com.lawding.calculationlog.repository.CalculationLogRepository;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 계산 내역 저장·조회.
 * <p>
 * 저장은 계산 API 응답과 분리되어 있습니다. 저장이 실패해도(테이블 없음·DB 일시 장애 등)
 * 계산 결과는 그대로 클라이언트에 반환되고, 경고 로그만 남깁니다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CalculationLogService {

    private final CalculationLogRepository calculationLogRepository;

    /** 저장 실패를 호출자(계산 API)로 전파하지 않습니다. */
    public void record(CalculationLog calculationLog) {
        try {
            calculationLogRepository.save(calculationLog);
        } catch (Exception e) {
            log.warn(
                "[calculation-log] 계산 내역 저장 실패 (계산 응답에는 영향 없음): calculationId={}, status={}, cause={}",
                calculationLog.getCalculationId(), calculationLog.getStatus(), e.toString());
        }
    }

    /** 최신순(created_at DESC, id DESC) 페이지 조회 + 기간/상태/유형/플랫폼 필터 */
    @Transactional(readOnly = true)
    public Page<CalculationLog> search(CalculationLogSearchCondition condition,
        Pageable pageable) {
        return calculationLogRepository.findAll(toSpecification(condition), pageable);
    }

    public static Pageable latestFirst(int page, int size) {
        return PageRequest.of(page, size,
            Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
    }

    private Specification<CalculationLog> toSpecification(CalculationLogSearchCondition condition) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (condition.status() != null) {
                predicates.add(cb.equal(root.get("status"), condition.status()));
            }
            if (condition.calculationType() != null) {
                predicates.add(cb.equal(root.get("calculationType"), condition.calculationType()));
            }
            if (condition.platform() != null) {
                predicates.add(cb.equal(cb.lower(root.get("platform")),
                    condition.platform().toLowerCase()));
            }
            if (condition.startDate() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"),
                    condition.startDate().atStartOfDay()));
            }
            if (condition.endDate() != null) {
                // 종료일은 그날 23:59:59 까지 포함 (다음날 00:00 미만)
                predicates.add(cb.lessThan(root.get("createdAt"),
                    condition.endDate().plusDays(1).atStartOfDay()));
            }

            return predicates.isEmpty() ? cb.conjunction()
                : cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
