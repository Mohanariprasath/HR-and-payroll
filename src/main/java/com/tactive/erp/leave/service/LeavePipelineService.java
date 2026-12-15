package com.tactive.erp.leave.service;

import com.tactive.erp.hr.entity.Employee;
import com.tactive.erp.hr.repository.EmployeeRepository;
import com.tactive.erp.leave.dto.LeaveAccrualResult;
import com.tactive.erp.leave.entity.LeaveBalance;
import com.tactive.erp.leave.entity.LeaveType;
import com.tactive.erp.leave.repository.LeaveBalanceRepository;
import com.tactive.erp.leave.repository.LeaveTypeRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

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
        accrueAnnualBalances(LocalDate.now().getYear());
    }

    /**
     * Initializes annual leave balances for all active employees and active leave types
     * for the given year, skipping any (employee, leaveType, year) that already exists.
     */
    @Transactional
    public LeaveAccrualResult accrueAnnualBalances(int year) {
        List<Employee> activeEmployees = employeeRepository.findByActiveTrue();
        List<LeaveType> activeLeaveTypes = leaveTypeRepository.findByActiveTrue();

        int created = 0;
        int skipped = 0;

        for (Employee employee : activeEmployees) {
            for (LeaveType leaveType : activeLeaveTypes) {
                boolean exists = leaveBalanceRepository
                        .findByEmployeeIdAndLeaveTypeIdAndLeaveYear(employee.getId(), leaveType.getId(), year)
                        .isPresent();
                if (exists) {
                    skipped++;
                    continue;
                }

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

        return new LeaveAccrualResult(year, activeEmployees.size(), created, skipped);
    }
}
