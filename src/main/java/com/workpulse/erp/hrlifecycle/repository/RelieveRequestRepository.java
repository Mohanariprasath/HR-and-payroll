package com.workpulse.erp.hrlifecycle.repository;

import com.workpulse.erp.hrlifecycle.entity.RelieveRequest;
import com.workpulse.erp.hrlifecycle.entity.RelieveStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;

public interface RelieveRequestRepository extends JpaRepository<RelieveRequest, Long> {
    boolean existsByEmployeeIdAndStatusIn(Long employeeId, Collection<RelieveStatus> statuses);
}
