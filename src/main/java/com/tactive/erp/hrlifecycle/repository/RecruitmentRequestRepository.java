package com.tactive.erp.hrlifecycle.repository;

import com.tactive.erp.hrlifecycle.entity.RecruitmentRequest;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecruitmentRequestRepository extends JpaRepository<RecruitmentRequest, Long> {
    boolean existsByRequestCode(String requestCode);
}
