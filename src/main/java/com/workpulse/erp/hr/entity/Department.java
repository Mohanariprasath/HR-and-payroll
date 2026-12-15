package com.workpulse.erp.hr.entity;

import com.workpulse.erp.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * JPA entity representing an organizational department to which employees are assigned.
 */
@Entity
@Table(name = "departments")
public class Department extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false)
    private boolean active = true;

    /** Returns the primary key of this department. */
    public Long getId() {
        return id;
    }

    /** Returns the unique department code. */
    public String getCode() {
        return code;
    }

    /** Sets the unique department code. */
    public void setCode(String code) {
        this.code = code;
    }

    /** Returns the human-readable department name. */
    public String getName() {
        return name;
    }

    /** Sets the human-readable department name. */
    public void setName(String name) {
        this.name = name;
    }

    /** Returns whether this department is active. */
    public boolean isActive() {
        return active;
    }

    /** Sets whether this department is active. */
    public void setActive(boolean active) {
        this.active = active;
    }
}
