package com.workpulse.erp.hr.repository;

import com.workpulse.erp.hr.entity.PayrollRun;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link PayrollRun} records.
 */
public interface PayrollRunRepository extends JpaRepository<PayrollRun, Long> {
    /** Checks whether payroll has already been executed for the given year and month (period-locking). */
    boolean existsByPayYearAndPayMonth(int payYear, int payMonth);
}
