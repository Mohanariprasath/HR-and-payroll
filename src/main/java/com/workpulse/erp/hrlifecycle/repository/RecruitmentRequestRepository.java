package com.workpulse.erp.hrlifecycle.repository;

import com.workpulse.erp.hrlifecycle.entity.RecruitmentRequest;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecruitmentRequestRepository extends JpaRepository<RecruitmentRequest, Long> {
    boolean existsByRequestCode(String requestCode);
}
