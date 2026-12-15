package com.workpulse.erp.hrlifecycle.entity;

import com.workpulse.erp.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "department_nocs")
public class DepartmentNoc extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "relieve_request_id", nullable = false)
    private RelieveRequest relieveRequest;

    @Column(name = "department_name", nullable = false, length = 100)
    private String departmentName;

    @Column(nullable = false)
    private boolean cleared = false;

    @Column(name = "cleared_by", length = 150)
    private String clearedBy;

    @Column(length = 500)
    private String remarks;

    @Column(name = "cleared_at")
    private LocalDateTime clearedAt;

    public Long getId() {
        return id;
    }

    public RelieveRequest getRelieveRequest() {
        return relieveRequest;
    }

    public void setRelieveRequest(RelieveRequest relieveRequest) {
        this.relieveRequest = relieveRequest;
    }

    public String getDepartmentName() {
        return departmentName;
    }

    public void setDepartmentName(String departmentName) {
        this.departmentName = departmentName;
    }

    public boolean isCleared() {
        return cleared;
    }

    public void setCleared(boolean cleared) {
        this.cleared = cleared;
    }

    public String getClearedBy() {
        return clearedBy;
    }

    public void setClearedBy(String clearedBy) {
        this.clearedBy = clearedBy;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public LocalDateTime getClearedAt() {
        return clearedAt;
    }

    public void setClearedAt(LocalDateTime clearedAt) {
        this.clearedAt = clearedAt;
    }
}
