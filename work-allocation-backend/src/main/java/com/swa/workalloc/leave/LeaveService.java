package com.swa.workalloc.leave;

import com.swa.workalloc.account.AccountStatus;
import com.swa.workalloc.account.LoginAccount;
import com.swa.workalloc.allocation.AllocationService;
import com.swa.workalloc.common.ApiException;
import com.swa.workalloc.employee.Availability;
import com.swa.workalloc.employee.Employee;
import com.swa.workalloc.employee.EmployeeRepository;
import com.swa.workalloc.employee.EmployeeResponse;
import com.swa.workalloc.employee.EmployeeService;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** M4: set AVAILABLE/ON_LEAVE. Never touches queue position; a return to AVAILABLE wakes the engine. */
@Service
public class LeaveService {

    private final EmployeeService employeeService;
    private final EmployeeRepository employees;
    private final LeaveLogRepository leaveLog;
    private final AllocationService allocationService;

    public LeaveService(EmployeeService employeeService, EmployeeRepository employees,
                         LeaveLogRepository leaveLog, AllocationService allocationService) {
        this.employeeService = employeeService;
        this.employees = employees;
        this.leaveLog = leaveLog;
        this.allocationService = allocationService;
    }

    @Transactional
    public EmployeeResponse setAvailability(Long organizationId, Long employeeId, Availability newStatus,
                                             Long changedBy) {
        Employee employee = employeeService.findEmployee(organizationId, employeeId);
        LoginAccount account = employeeService.findAccount(employee);
        if (account.getStatus() == AccountStatus.DISABLED) {
            throw new ApiException(HttpStatus.CONFLICT, "Employee is deactivated.");
        }

        Availability previous = employee.getAvailability();
        employee.setAvailability(newStatus);
        employees.save(employee);

        LeaveLog log = new LeaveLog();
        log.setOrganizationId(organizationId);
        log.setEmployeeId(employeeId);
        log.setNewStatus(newStatus);
        log.setChangedBy(changedBy);
        log.setChangedAt(Instant.now());
        leaveLog.save(log);

        if (previous == Availability.ON_LEAVE && newStatus == Availability.AVAILABLE) {
            allocationService.assignPendingTasks(organizationId);
        }

        return employeeService.get(organizationId, employeeId);
    }
}
