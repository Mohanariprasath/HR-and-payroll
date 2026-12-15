package com.tactive.erp.hrlifecycle.repository;

import com.tactive.erp.hrlifecycle.entity.DepartmentNoc;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DepartmentNocRepository extends JpaRepository<DepartmentNoc, Long> {
    List<DepartmentNoc> findByRelieveRequestIdOrderByIdAsc(Long relieveRequestId);
    boolean existsByRelieveRequestIdAndClearedFalse(Long relieveRequestId);
}
