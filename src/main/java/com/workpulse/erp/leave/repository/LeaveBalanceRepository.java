package com.workpulse.erp.leave.repository;

import com.workpulse.erp.leave.entity.LeaveBalance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LeaveBalanceRepository extends JpaRepository<LeaveBalance, Long> {
    Optional<LeaveBalance> findByEmployeeIdAndLeaveTypeIdAndLeaveYear(Long employeeId, Long leaveTypeId, int leaveYear);
    List<LeaveBalance> findByEmployeeIdAndLeaveYear(Long employeeId, int leaveYear);
    List<LeaveBalance> findByEmployeeId(Long employeeId);
    List<LeaveBalance> findByLeaveYear(int leaveYear);
}
