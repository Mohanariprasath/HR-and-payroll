package com.tactive.erp.hrlifecycle.repository;

import com.tactive.erp.hrlifecycle.entity.Candidate;
import com.tactive.erp.hrlifecycle.entity.CandidateStage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CandidateRepository extends JpaRepository<Candidate, Long> {
    List<Candidate> findByRecruitmentRequestId(Long recruitmentRequestId);
    long countByRecruitmentRequestIdAndStage(Long recruitmentRequestId, CandidateStage stage);
}
