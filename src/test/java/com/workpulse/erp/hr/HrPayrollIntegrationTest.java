package com.workpulse.erp.hr;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workpulse.erp.hr.dto.CreateDepartmentRequest;
import com.workpulse.erp.hr.dto.CreateEmployeeRequest;
import com.workpulse.erp.hr.dto.CreateSalaryStructureRequest;
import com.workpulse.erp.hr.dto.LogAttendanceRequest;
import com.workpulse.erp.hr.dto.RunPayrollRequest;
import com.workpulse.erp.hr.entity.AttendanceStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HrPayrollIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @WithMockUser(username = "hr@workpulse.local", roles = {"HR_ADMIN"})
    void endToEndHrPayrollAndConflictFlow() throws Exception {
        // 1. Create department
        MvcResult deptRes = mockMvc.perform(post("/api/v1/hr/departments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateDepartmentRequest("ENG", "Engineering"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("ENG"))
                .andReturn();
        long deptId = objectMapper.readTree(deptRes.getResponse().getContentAsString()).get("id").asLong();

        // 2. Create employee
        MvcResult empRes = mockMvc.perform(post("/api/v1/hr/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateEmployeeRequest(
                                "EMP-101",
                                "Alice Johnson",
                                "alice.johnson@workpulse.local",
                                deptId,
                                "Senior Engineer",
                                LocalDate.of(2025, 1, 15)
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.employeeCode").value("EMP-101"))
                .andReturn();
        long empId = objectMapper.readTree(empRes.getResponse().getContentAsString()).get("id").asLong();

        // 3. Setup salary structure: basic 2500 + allowances 500 = 3000 gross, tax 200
        mockMvc.perform(post("/api/v1/hr/employees/" + empId + "/salary-structure")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateSalaryStructureRequest(
                                new BigDecimal("2500.00"),
                                new BigDecimal("500.00"),
                                new BigDecimal("200.00"),
                                LocalDate.of(2026, 1, 1)
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.basicSalary").value(2500.00));

        // 4. Log single attendance (1 ABSENT = 1.0 unpaid day)
        mockMvc.perform(post("/api/v1/hr/attendance")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LogAttendanceRequest(
                                empId,
                                LocalDate.of(2026, 4, 2),
                                AttendanceStatus.ABSENT,
                                "Sick without leave"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ABSENT"));

        // 5. Import CSV attendance (1 HALF_DAY = 0.5 unpaid day, plus 1 PRESENT)
        String csv = "employeeCode,workDate,status,remarks\n"
                + "EMP-101,2026-04-03,HALF_DAY,Left early\n"
                + "EMP-101,2026-04-04,PRESENT,Full day\n";
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "attendance.csv",
                "text/csv",
                csv.getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/api/v1/hr/pipeline/import-attendance-csv").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRows").value(2))
                .andExpect(jsonPath("$.importedCount").value(2))
                .andExpect(jsonPath("$.skippedCount").value(0));

        // 6. Run payroll for April 2026 (30 days):
        //    gross = 3000.00, unpaidDays = 1.50
        //    unpaidDeduction = (3000 / 30) * 1.5 = 150.00
        //    netPay = 3000.00 - 150.00 - 200.00 = 2650.00
        MvcResult runRes = mockMvc.perform(post("/api/v1/hr/payroll/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RunPayrollRequest(2026, 4))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.totalEmployees").value(1))
                .andReturn();
        long runId = objectMapper.readTree(runRes.getResponse().getContentAsString()).get("id").asLong();

        // Verify payslip calculation
        MvcResult payslipRes = mockMvc.perform(get("/api/v1/hr/payroll/runs/" + runId + "/payslips"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode payslips = objectMapper.readTree(payslipRes.getResponse().getContentAsString());
        assertThat(payslips.size()).isEqualTo(1);
        assertThat(payslips.get(0).get("grossPay").decimalValue()).isEqualByComparingTo("3000.00");
        assertThat(payslips.get(0).get("unpaidDays").decimalValue()).isEqualByComparingTo("1.50");
        assertThat(payslips.get(0).get("unpaidDeduction").decimalValue()).isEqualByComparingTo("150.00");
        assertThat(payslips.get(0).get("netPay").decimalValue()).isEqualByComparingTo("2650.00");

        long payslipId = payslips.get(0).get("id").asLong();
        MvcResult pdfRes = mockMvc.perform(get("/api/v1/hr/payslips/" + payslipId + "/pdf"))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(pdfRes.getResponse().getContentType()).isEqualTo("application/pdf");
        assertThat(pdfRes.getResponse().getContentAsByteArray()).startsWith("%PDF".getBytes());

        // 7. Duplicate payroll period -> 409 Conflict
        mockMvc.perform(post("/api/v1/hr/payroll/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RunPayrollRequest(2026, 4))))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(username = "emp@workpulse.local", roles = {"EMPLOYEE"})
    void rbacBlocksUnauthorizedHrMutations() throws Exception {
        mockMvc.perform(post("/api/v1/hr/departments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateDepartmentRequest("OPS", "Operations"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/hr/payroll/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RunPayrollRequest(2026, 5))))
                .andExpect(status().isForbidden());
    }
}
