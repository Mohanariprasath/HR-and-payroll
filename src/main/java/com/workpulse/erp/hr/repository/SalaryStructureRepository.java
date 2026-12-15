package com.workpulse.erp.hr.repository;

import com.workpulse.erp.hr.entity.SalaryStructure;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Spring Data JPA repository for {@link SalaryStructure} records.
 */
public interface SalaryStructureRepository extends JpaRepository<SalaryStructure, Long> {
    /** Finds the active salary structure configured for a given employee. */
    Optional<SalaryStructure> findByEmployeeId(Long employeeId);
}
