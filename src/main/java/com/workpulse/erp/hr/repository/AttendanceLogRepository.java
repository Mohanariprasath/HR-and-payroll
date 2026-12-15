package com.workpulse.erp.hr.repository;

import com.workpulse.erp.hr.entity.AttendanceLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link AttendanceLog} records.
 */
public interface AttendanceLogRepository extends JpaRepository<AttendanceLog, Long> {
    /** Finds an employee's attendance log for a specific date (used for upsert). */
    Optional<AttendanceLog> findByEmployeeIdAndWorkDate(Long employeeId, LocalDate workDate);

    /** Returns all attendance logs for one employee within an inclusive date range. */
    List<AttendanceLog> findByEmployeeIdAndWorkDateBetween(Long employeeId, LocalDate start, LocalDate end);

    /** Returns all attendance logs across all employees within an inclusive date range. */
    List<AttendanceLog> findByWorkDateBetween(LocalDate start, LocalDate end);

    /** Returns all attendance logs recorded for a given employee. */
    List<AttendanceLog> findByEmployeeId(Long employeeId);
}
