package com.workpulse.erp.hrlifecycle.repository;

import com.workpulse.erp.hrlifecycle.entity.Candidate;
import com.workpulse.erp.hrlifecycle.entity.CandidateStage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CandidateRepository extends JpaRepository<Candidate, Long> {
    List<Candidate> findByRecruitmentRequestId(Long recruitmentRequestId);
    long countByRecruitmentRequestIdAndStage(Long recruitmentRequestId, CandidateStage stage);
}
