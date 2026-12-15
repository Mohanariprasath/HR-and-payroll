package com.workpulse.erp.hr.repository;

import com.workpulse.erp.hr.entity.Payslip;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Spring Data JPA repository for {@link Payslip} records.
 */
public interface PayslipRepository extends JpaRepository<Payslip, Long> {
    /** Returns all payslips generated as part of the given payroll run. */
    List<Payslip> findByPayrollRunId(Long payrollRunId);
}
