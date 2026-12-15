package com.workpulse.erp.leave.repository;

import com.workpulse.erp.leave.entity.ApprovalStep;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApprovalStepRepository extends JpaRepository<ApprovalStep, Long> {
    List<ApprovalStep> findByLeaveRequestIdOrderByDecidedAtAsc(Long leaveRequestId);
}
