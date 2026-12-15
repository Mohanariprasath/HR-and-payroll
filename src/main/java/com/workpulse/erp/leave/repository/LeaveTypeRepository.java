package com.workpulse.erp.leave.repository;

import com.workpulse.erp.leave.entity.LeaveType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LeaveTypeRepository extends JpaRepository<LeaveType, Long> {
    boolean existsByCode(String code);
    Optional<LeaveType> findByCode(String code);
    List<LeaveType> findByActiveTrue();
}
