package com.workpulse.erp.hr.repository;

import com.workpulse.erp.hr.entity.Employee;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link Employee} entities.
 */
public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    /** Checks whether an employee code is already registered. */
    boolean existsByEmployeeCode(String employeeCode);

    /** Checks whether an employee email address is already registered. */
    boolean existsByEmail(String email);

    /** Looks up an employee by their unique employee code (used during CSV import). */
    Optional<Employee> findByEmployeeCode(String employeeCode);

    /** Returns a paginated slice of employees belonging to the given department. */
    Page<Employee> findByDepartmentId(Long departmentId, Pageable pageable);

    /** Returns all active employees eligible for payroll processing. */
    List<Employee> findByActiveTrue();
}
