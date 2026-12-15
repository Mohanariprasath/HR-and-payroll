package com.workpulse.erp.hrlifecycle;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workpulse.erp.hr.dto.CreateDepartmentRequest;
import com.workpulse.erp.hr.entity.Employee;
import com.workpulse.erp.hr.repository.EmployeeRepository;
import com.workpulse.erp.hrlifecycle.dto.AdvanceCandidateRequest;
import com.workpulse.erp.hrlifecycle.dto.ClearNocRequest;
import com.workpulse.erp.hrlifecycle.dto.CreateCandidateRequest;
import com.workpulse.erp.hrlifecycle.dto.CreateCompanyDocumentRequest;
import com.workpulse.erp.hrlifecycle.dto.CreateRecruitmentRequest;
import com.workpulse.erp.hrlifecycle.dto.CreateRelieveRequest;
import com.workpulse.erp.hrlifecycle.dto.CreateSupportRequest;
import com.workpulse.erp.hrlifecycle.dto.SettleFnfRequest;
import com.workpulse.erp.hrlifecycle.entity.CandidateStage;
import com.workpulse.erp.hrlifecycle.entity.DocumentCategory;
import com.workpulse.erp.hrlifecycle.entity.SupportRequestType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HrLifecycleIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Test
    @WithMockUser(username = "hr.admin@workpulse.local", roles = {"HR_ADMIN"})
    void fullConstructionHrLifecycleFlow() throws Exception {
        // 1. Setup Department
        MvcResult deptRes = mockMvc.perform(post("/api/v1/hr/departments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateDepartmentRequest("SITE-OPS", "Site Operations"))))
                .andExpect(status().isCreated())
                .andReturn();
        long deptId = objectMapper.readTree(deptRes.getResponse().getContentAsString()).get("id").asLong();

        // 2. Recruitment: Create Request -> Add Candidate -> Advance to JOINED
        MvcResult reqRes = mockMvc.perform(post("/api/v1/hr-lifecycle/recruitment/requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateRecruitmentRequest(
                                "REQ-2026-001",
                                deptId,
                                "Site Civil Engineer",
                                1,
                                null
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn();
        long recruitmentReqId = objectMapper.readTree(reqRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/v1/hr-lifecycle/recruitment/requests"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].requestCode").value("REQ-2026-001"));

        MvcResult candRes = mockMvc.perform(post("/api/v1/hr-lifecycle/recruitment/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateCandidateRequest(
                                recruitmentReqId,
                                "Ravi Kumar",
                                "ravi.kumar@workpulse.local",
                                "+91-9876543210",
                                "AutoCAD, RCC, Site Supervision"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stage").value("RESUME_BANK"))
                .andReturn();
        long candidateId = objectMapper.readTree(candRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/v1/hr-lifecycle/recruitment/candidates")
                        .param("requestId", String.valueOf(recruitmentReqId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].fullName").value("Ravi Kumar"));

        mockMvc.perform(post("/api/v1/hr-lifecycle/recruitment/candidates/" + candidateId + "/advance")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AdvanceCandidateRequest(
                                CandidateStage.INTERVIEWING, null, "Strong site experience"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stage").value("INTERVIEWING"));

        mockMvc.perform(post("/api/v1/hr-lifecycle/recruitment/candidates/" + candidateId + "/advance")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AdvanceCandidateRequest(
                                CandidateStage.OFFERED, new BigDecimal("65000.00"), "Offer extended"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stage").value("OFFERED"));

        MvcResult joinedRes = mockMvc.perform(post("/api/v1/hr-lifecycle/recruitment/candidates/" + candidateId + "/advance")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AdvanceCandidateRequest(
                                CandidateStage.JOINED, null, "Background verified and joined"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stage").value("JOINED"))
                .andExpect(jsonPath("$.hiredEmployeeId").isNumber())
                .andReturn();

        long hiredEmployeeId = objectMapper.readTree(joinedRes.getResponse().getContentAsString())
                .get("hiredEmployeeId").asLong();

        Employee hiredEmployee = employeeRepository.findById(hiredEmployeeId).orElseThrow();
        assertThat(hiredEmployee.getFullName()).isEqualTo("Ravi Kumar");
        assertThat(hiredEmployee.getEmail()).isEqualTo("ravi.kumar@workpulse.local");
        assertThat(hiredEmployee.isActive()).isTrue();

        // 3. Admin Documents & Support/Accommodation
        mockMvc.perform(post("/api/v1/hr-lifecycle/admin/documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateCompanyDocumentRequest(
                                "DOC-POL-01",
                                "Site Safety Policy 2026",
                                DocumentCategory.COMPANY_POLICY,
                                hiredEmployeeId,
                                "https://docs.workpulse.local/safety-2026.pdf",
                                "All Site Engineers"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.docCode").value("DOC-POL-01"));

        mockMvc.perform(get("/api/v1/hr-lifecycle/admin/documents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Site Safety Policy 2026"));

        MvcResult supportRes = mockMvc.perform(post("/api/v1/hr-lifecycle/admin/support")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateSupportRequest(
                                hiredEmployeeId,
                                SupportRequestType.ACCOMMODATION,
                                "Need single room near Metro Phase 2 site camp"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn();
        long supportId = objectMapper.readTree(supportRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/v1/hr-lifecycle/admin/support"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].requestType").value("ACCOMMODATION"));

        mockMvc.perform(post("/api/v1/hr-lifecycle/admin/support/" + supportId + "/close"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));

        // 4. Relieve (Offboarding & F&F)
        MvcResult relieveRes = mockMvc.perform(post("/api/v1/hr-lifecycle/relieve/requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateRelieveRequest(
                                hiredEmployeeId,
                                LocalDate.of(2026, 12, 31),
                                "Project completion relocation",
                                "Handing over site drawings"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("NOC_PENDING"))
                .andReturn();
        long relieveId = objectMapper.readTree(relieveRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult nocsRes = mockMvc.perform(get("/api/v1/hr-lifecycle/relieve/requests/" + relieveId + "/nocs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andReturn();

        JsonNode nocsNode = objectMapper.readTree(nocsRes.getResponse().getContentAsString());

        // Attempting F&F before clearing NOCs must fail
        mockMvc.perform(post("/api/v1/hr-lifecycle/relieve/requests/" + relieveId + "/settle-fnf")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SettleFnfRequest(
                                new BigDecimal("45000.00"), "Early attempt"))))
                .andExpect(status().isBadRequest());

        // Clear all 3 NOCs
        for (JsonNode noc : nocsNode) {
            long nocId = noc.get("id").asLong();
            mockMvc.perform(post("/api/v1/hr-lifecycle/relieve/nocs/" + nocId + "/clear")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new ClearNocRequest("Cleared"))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.cleared").value(true));
        }

        // Verify RelieveRequest is now NOC_CLEARED
        mockMvc.perform(get("/api/v1/hr-lifecycle/relieve/requests"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("NOC_CLEARED"));

        // Settle F&F -> RELIEVED & employee inactive
        mockMvc.perform(post("/api/v1/hr-lifecycle/relieve/requests/" + relieveId + "/settle-fnf")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SettleFnfRequest(
                                new BigDecimal("45000.00"), "Final settlement paid via NEFT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RELIEVED"))
                .andExpect(jsonPath("$.fnfAmount").value(45000.00));

        Employee relievedEmployee = employeeRepository.findById(hiredEmployeeId).orElseThrow();
        assertThat(relievedEmployee.isActive()).isFalse();
    }
}
