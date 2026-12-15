package com.tactive.erp.hr.repository;

import com.tactive.erp.hr.entity.Employee;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    boolean existsByEmployeeCode(String employeeCode);
    boolean existsByEmail(String email);
    Optional<Employee> findByEmployeeCode(String employeeCode);
    Page<Employee> findByDepartmentId(Long departmentId, Pageable pageable);
    List<Employee> findByActiveTrue();
}
