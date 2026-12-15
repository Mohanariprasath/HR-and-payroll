package com.tactive.erp.hr.repository;

import com.tactive.erp.hr.entity.PayrollRun;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PayrollRunRepository extends JpaRepository<PayrollRun, Long> {
    boolean existsByPayYearAndPayMonth(int payYear, int payMonth);
}
