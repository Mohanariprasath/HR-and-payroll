package com.workpulse.erp.leave;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workpulse.erp.hr.entity.Department;
import com.workpulse.erp.hr.entity.Employee;
import com.workpulse.erp.hr.repository.DepartmentRepository;
import com.workpulse.erp.hr.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LeaveIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    private Long employeeId;

    @BeforeEach
    void setUpEmployee() {
        String deptCode = "ENG-" + System.nanoTime();
        Department dept = new Department();
        dept.setCode(deptCode);
        dept.setName("Engineering");
        dept = departmentRepository.save(dept);

        String empCode = "EMP-" + System.nanoTime();
        Employee emp = new Employee();
        emp.setEmployeeCode(empCode);
        emp.setFullName("Alice Leave");
        emp.setEmail(empCode.toLowerCase() + "@workpulse.local");
        emp.setDepartment(dept);
        emp.setDesignation("Software Engineer");
        emp.setJoiningDate(LocalDate.of(2024, 1, 10));
        emp.setActive(true);
        employeeId = employeeRepository.save(emp).getId();
    }

    @Test
    @WithMockUser(username = "hr@workpulse.local", roles = {"HR_ADMIN"})
    void fullLeaveFlow_createAllocateSubmitApproveCancelAndAccrue() throws Exception {
        String code = "AL" + (System.nanoTime() % 100000);
        MvcResult typeResult = mockMvc.perform(post("/api/v1/leave/types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "%s",
                                  "name": "Annual Leave",
                                  "annualAllowance": 15,
                                  "paid": true
                                }
                                """.formatted(code)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code", is(code)))
                .andReturn();

        Long leaveTypeId = objectMapper.readTree(typeResult.getResponse().getContentAsString()).get("id").asLong();

        // Create a holiday on Wednesday 2026-07-15
        mockMvc.perform(post("/api/v1/leave/holidays")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "holidayDate": "2026-07-15",
                                  "name": "Mid-Year Holiday"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name", is("Mid-Year Holiday")));

        // Allocate 10 days for 2026
        mockMvc.perform(post("/api/v1/leave/balances/allocate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "employeeId": %d,
                                  "leaveTypeId": %d,
                                  "leaveYear": 2026,
                                  "days": 10.00
                                }
                                """.formatted(employeeId, leaveTypeId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allocatedDays", is(10.0)))
                .andExpect(jsonPath("$.remainingDays", is(10.0)));

        // Submit leave Mon 2026-07-13 to Fri 2026-07-17 (5 weekdays minus 1 holiday = 4 days)
        MvcResult submitResult = mockMvc.perform(post("/api/v1/leave/requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "employeeId": %d,
                                  "leaveTypeId": %d,
                                  "startDate": "2026-07-13",
                                  "endDate": "2026-07-17",
                                  "reason": "Family trip"
                                }
                                """.formatted(employeeId, leaveTypeId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.daysRequested", is(4)))
                .andExpect(jsonPath("$.status", is("PENDING")))
                .andReturn();

        Long requestId = objectMapper.readTree(submitResult.getResponse().getContentAsString()).get("id").asLong();

        // Overlapping request should return 409 Conflict
        mockMvc.perform(post("/api/v1/leave/requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "employeeId": %d,
                                  "leaveTypeId": %d,
                                  "startDate": "2026-07-16",
                                  "endDate": "2026-07-20",
                                  "reason": "Overlap"
                                }
                                """.formatted(employeeId, leaveTypeId)))
                .andExpect(status().isConflict());

        // Approve request -> usedDays becomes 4.0
        mockMvc.perform(post("/api/v1/leave/requests/{id}/decide", requestId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "decision": "APPROVED",
                                  "comments": "Enjoy your trip"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("APPROVED")));

        mockMvc.perform(get("/api/v1/leave/balances")
                        .param("employeeId", employeeId.toString())
                        .param("year", "2026"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].usedDays", is(4.0)))
                .andExpect(jsonPath("$[0].remainingDays", is(6.0)));

        // Cancel approved request -> usedDays restored to 0.0
        mockMvc.perform(post("/api/v1/leave/requests/{id}/cancel", requestId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CANCELLED")));

        mockMvc.perform(get("/api/v1/leave/balances")
                        .param("employeeId", employeeId.toString())
                        .param("year", "2026"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].usedDays", is(0.0)))
                .andExpect(jsonPath("$[0].remainingDays", is(10.0)));

        // Accrual pipeline for 2027 initializes balances for active employees
        mockMvc.perform(post("/api/v1/leave/pipeline/accrue")
                        .param("year", "2027"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leaveYear", is(2027)))
                .andExpect(jsonPath("$.balancesCreated", greaterThanOrEqualTo(1)));
    }

    @Test
    @WithMockUser(username = "employee@workpulse.local", roles = {"USER"})
    void rbac_regularUserCannotCreateLeaveTypeOrDecideRequest() throws Exception {
        mockMvc.perform(post("/api/v1/leave/types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "SL",
                                  "name": "Sick Leave",
                                  "annualAllowance": 10,
                                  "paid": true
                                }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/leave/requests/1/decide")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "decision": "APPROVED",
                                  "comments": "Self-approve"
                                }
                                """))
                .andExpect(status().isForbidden());
    }
}
