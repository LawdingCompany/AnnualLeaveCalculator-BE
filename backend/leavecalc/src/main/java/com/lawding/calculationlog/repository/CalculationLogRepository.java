package com.lawding.calculationlog.repository;

import com.lawding.calculationlog.entity.CalculationLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface CalculationLogRepository
    extends JpaRepository<CalculationLog, Long>, JpaSpecificationExecutor<CalculationLog> {

}
