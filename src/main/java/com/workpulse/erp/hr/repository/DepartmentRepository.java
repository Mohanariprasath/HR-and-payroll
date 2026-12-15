package com.workpulse.erp.hr.repository;

import com.workpulse.erp.hr.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Spring Data JPA repository for {@link Department} entities.
 */
public interface DepartmentRepository extends JpaRepository<Department, Long> {
    /** Checks whether a department with the given unique code already exists. */
    boolean existsByCode(String code);

    /** Looks up a department by its unique code. */
    Optional<Department> findByCode(String code);
}
