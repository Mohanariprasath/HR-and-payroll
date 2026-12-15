package com.workpulse.erp.hrlifecycle.entity;

import com.workpulse.erp.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "candidates")
public class Candidate extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recruitment_request_id", nullable = false)
    private RecruitmentRequest recruitmentRequest;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(nullable = false, length = 150)
    private String email;

    @Column(length = 50)
    private String phone;

    @Column(length = 500)
    private String skills;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CandidateStage stage = CandidateStage.RESUME_BANK;

    @Column(name = "offer_salary", precision = 15, scale = 2)
    private BigDecimal offerSalary;

    @Column(name = "interview_notes", length = 1000)
    private String interviewNotes;

    @Column(name = "hired_employee_id")
    private Long hiredEmployeeId;

    public Long getId() {
        return id;
    }

    public RecruitmentRequest getRecruitmentRequest() {
        return recruitmentRequest;
    }

    public void setRecruitmentRequest(RecruitmentRequest recruitmentRequest) {
        this.recruitmentRequest = recruitmentRequest;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getSkills() {
        return skills;
    }

    public void setSkills(String skills) {
        this.skills = skills;
    }

    public CandidateStage getStage() {
        return stage;
    }

    public void setStage(CandidateStage stage) {
        this.stage = stage;
    }

    public BigDecimal getOfferSalary() {
        return offerSalary;
    }

    public void setOfferSalary(BigDecimal offerSalary) {
        this.offerSalary = offerSalary;
    }

    public String getInterviewNotes() {
        return interviewNotes;
    }

    public void setInterviewNotes(String interviewNotes) {
        this.interviewNotes = interviewNotes;
    }

    public Long getHiredEmployeeId() {
        return hiredEmployeeId;
    }

    public void setHiredEmployeeId(Long hiredEmployeeId) {
        this.hiredEmployeeId = hiredEmployeeId;
    }
}
