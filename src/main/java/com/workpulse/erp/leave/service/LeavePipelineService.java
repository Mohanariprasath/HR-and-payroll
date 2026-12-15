package com.workpulse.erp.leave.service;

import com.workpulse.erp.hr.entity.Employee;
import com.workpulse.erp.hr.repository.EmployeeRepository;
import com.workpulse.erp.leave.dto.LeaveAccrualResult;
import com.workpulse.erp.leave.entity.LeaveBalance;
import com.workpulse.erp.leave.entity.LeaveType;
import com.workpulse.erp.leave.repository.LeaveBalanceRepository;
import com.workpulse.erp.leave.repository.LeaveTypeRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Batch/scheduled service responsible for annual leave balance accrual.
 * <p>
 * Runs automatically on January 1st at 01:00 AM and can also be invoked manually
 * via {@code POST /api/v1/leave/pipeline/accrue}.
 */
@Service
public class LeavePipelineService {

    private final EmployeeRepository employeeRepository;
    private final LeaveTypeRepository leaveTypeRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;

    public LeavePipelineService(
            EmployeeRepository employeeRepository,
            LeaveTypeRepository leaveTypeRepository,
            LeaveBalanceRepository leaveBalanceRepository
    ) {
        this.employeeRepository = employeeRepository;
        this.leaveTypeRepository = leaveTypeRepository;
        this.leaveBalanceRepository = leaveBalanceRepository;
    }

    /**
     * Runs every January 1st at 01:00 AM to initialize annual leave balances for active employees.
     */
    @Scheduled(cron = "0 0 1 1 1 *")
    @Transactional
    public void scheduledAnnualAccrual() {
        // Accrue balances for the current calendar year when the cron fires
        accrueAnnualBalances(LocalDate.now().getYear());
    }

    /**
     * Initializes annual leave balances for all active employees and active leave types
     * for the given year, skipping any (employee, leaveType, year) that already exists.
     *
     * @param year target calendar year for which balances should be created
     * @return summary counts of active employees processed, balances created, and existing balances skipped
     */
    @Transactional
    public LeaveAccrualResult accrueAnnualBalances(int year) {
        // Step 1: Load all active employees and all active leave types
        List<Employee> activeEmployees = employeeRepository.findByActiveTrue();
        List<LeaveType> activeLeaveTypes = leaveTypeRepository.findByActiveTrue();

        int created = 0;
        int skipped = 0;

        // Step 2: Iterate over every (employee, leaveType) pair for the target year
        for (Employee employee : activeEmployees) {
            for (LeaveType leaveType : activeLeaveTypes) {
                // Step 3: Check idempotency — skip if a balance record already exists for this year
                boolean exists = leaveBalanceRepository
                        .findByEmployeeIdAndLeaveTypeIdAndLeaveYear(employee.getId(), leaveType.getId(), year)
                        .isPresent();
                if (exists) {
                    skipped++;
                    continue;
                }

                // Step 4: Create a fresh balance initialized with the leave type's annual allowance and 0 used days
                LeaveBalance balance = new LeaveBalance();
                balance.setEmployee(employee);
                balance.setLeaveType(leaveType);
                balance.setLeaveYear(year);
                balance.setAllocatedDays(BigDecimal.valueOf(leaveType.getAnnualAllowance()));
                balance.setUsedDays(BigDecimal.ZERO);
                leaveBalanceRepository.save(balance);
                created++;
            }
        }

        // Step 5: Return an audit summary of the accrual run
        return new LeaveAccrualResult(year, activeEmployees.size(), created, skipped);
    }
}
