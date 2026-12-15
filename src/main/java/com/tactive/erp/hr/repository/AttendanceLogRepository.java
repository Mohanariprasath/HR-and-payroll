package com.tactive.erp.hr.repository;

import com.tactive.erp.hr.entity.AttendanceLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceLogRepository extends JpaRepository<AttendanceLog, Long> {
    Optional<AttendanceLog> findByEmployeeIdAndWorkDate(Long employeeId, LocalDate workDate);
    List<AttendanceLog> findByEmployeeIdAndWorkDateBetween(Long employeeId, LocalDate start, LocalDate end);
    List<AttendanceLog> findByWorkDateBetween(LocalDate start, LocalDate end);
    List<AttendanceLog> findByEmployeeId(Long employeeId);
}
