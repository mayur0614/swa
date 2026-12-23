package com.swa.workalloc.employee;

import com.swa.workalloc.account.AccountStatus;
import com.swa.workalloc.account.LoginAccount;
import com.swa.workalloc.account.LoginAccountRepository;
import com.swa.workalloc.account.Role;
import com.swa.workalloc.allocation.QueueService;
import com.swa.workalloc.allocation.WorkQueue;
import com.swa.workalloc.allocation.WorkQueueRepository;
import com.swa.workalloc.common.ApiException;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** M3: admin CRUD over employees. Creating one also opens a login and a queue place, in one transaction. */
@Service
public class EmployeeService {

    private final EmployeeRepository employees;
    private final LoginAccountRepository accounts;
    private final WorkQueueRepository workQueue;
    private final PasswordEncoder passwordEncoder;
    private final QueueService queueService;
    private final com.swa.workalloc.allocation.AllocationService allocationService;

    public EmployeeService(EmployeeRepository employees, LoginAccountRepository accounts,
                            WorkQueueRepository workQueue, PasswordEncoder passwordEncoder,
                            QueueService queueService,
                            com.swa.workalloc.allocation.AllocationService allocationService) {
        this.employees = employees;
        this.accounts = accounts;
        this.workQueue = workQueue;
        this.passwordEncoder = passwordEncoder;
        this.queueService = queueService;
        this.allocationService = allocationService;
    }

    @Transactional
    public EmployeeResponse create(Long organizationId, EmployeeCreateRequest req) {
        if (accounts.findByEmailIgnoreCase(req.email().trim()).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "email: already in use.");
        }

        LoginAccount account = new LoginAccount();
        account.setOrganizationId(organizationId);
        account.setEmail(req.email().trim());
        account.setPasswordHash(passwordEncoder.encode(req.temporaryPassword()));
        account.setRole(Role.USER);
        account.setStatus(AccountStatus.ACTIVE);
        account = accounts.save(account);

        Employee employee = new Employee();
        employee.setOrganizationId(organizationId);
        employee.setAccountId(account.getId());
        employee.setFullName(req.fullName().trim());
        employee.setDateOfBirth(req.dateOfBirth());
        requireSomeWorkType(req.canHeavy(), req.canLight());
        employee.setCanHeavy(req.canHeavy());
        employee.setCanLight(req.canLight());
        employee.setAvailability(Availability.AVAILABLE);
        employee.setWorkState(WorkState.FREE);
        employee = employees.save(employee);

        queueService.addToTail(employee.getId(), organizationId);
        allocationService.assignPendingTasks(organizationId);

        return toResponse(employee, account, workQueue.findByEmployeeId(employee.getId()).orElse(null));
    }

    @Transactional(readOnly = true)
    public List<EmployeeResponse> list(Long organizationId) {
        List<Employee> all = employees.findByOrganizationIdOrderByFullNameAsc(organizationId);
        Map<Long, LoginAccount> accountsById = accounts.findAllById(all.stream().map(Employee::getAccountId).toList())
                .stream().collect(Collectors.toMap(LoginAccount::getId, Function.identity()));
        Map<Long, WorkQueue> queueByEmployee = workQueue.findByOrganizationIdOrderByPositionAsc(organizationId)
                .stream().collect(Collectors.toMap(WorkQueue::getEmployeeId, Function.identity()));

        return all.stream()
                .map(e -> toResponse(e, accountsById.get(e.getAccountId()), queueByEmployee.get(e.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public UserProfileResponse ownProfile(Long organizationId, Long accountId) {
        Employee employee = employees.findByAccountIdAndOrganizationId(accountId, organizationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not found."));
        WorkQueue place = workQueue.findByEmployeeId(employee.getId()).orElse(null);
        return new UserProfileResponse(employee.getFullName(), employee.getAge(), employee.getAvailability(),
                place != null ? place.getPosition() : null);
    }

    @Transactional(readOnly = true)
    public EmployeeResponse get(Long organizationId, Long employeeId) {
        Employee employee = findEmployee(organizationId, employeeId);
        LoginAccount account = findAccount(employee);
        return toResponse(employee, account, workQueue.findByEmployeeId(employeeId).orElse(null));
    }

    @Transactional
    public EmployeeResponse update(Long organizationId, Long employeeId, EmployeeUpdateRequest req) {
        Employee employee = findEmployee(organizationId, employeeId);
        employee.setFullName(req.fullName().trim());
        employee.setDateOfBirth(req.dateOfBirth());
        boolean heavy = req.canHeavy() != null ? req.canHeavy() : employee.isCanHeavy();
        boolean light = req.canLight() != null ? req.canLight() : employee.isCanLight();
        requireSomeWorkType(heavy, light);
        employee.setCanHeavy(heavy);
        employee.setCanLight(light);
        employee = employees.save(employee);
        allocationService.assignPendingTasks(organizationId);
        LoginAccount account = findAccount(employee);
        return toResponse(employee, account, workQueue.findByEmployeeId(employeeId).orElse(null));
    }

    /** Deactivate: history stays, but the account can't log in and the employee leaves the queue. */
    @Transactional
    public void deactivate(Long organizationId, Long employeeId) {
        Employee employee = findEmployee(organizationId, employeeId);
        LoginAccount account = findAccount(employee);
        if (account.getStatus() == AccountStatus.DISABLED) {
            throw new ApiException(HttpStatus.CONFLICT, "Employee is already deactivated.");
        }
        account.setStatus(AccountStatus.DISABLED);
        accounts.save(account);
        queueService.removeFromQueue(employeeId);
        allocationService.withdrawUnanswered(organizationId, employeeId);
    }

    @Transactional(readOnly = true)
    public Employee findByAccount(Long organizationId, Long accountId) {
        return employees.findByAccountIdAndOrganizationId(accountId, organizationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not found."));
    }

    public Employee findEmployee(Long organizationId, Long employeeId) {
        return employees.findByIdAndOrganizationId(employeeId, organizationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not found."));
    }

    public LoginAccount findAccount(Employee employee) {
        return accounts.findById(employee.getAccountId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not found."));
    }

    private void requireSomeWorkType(boolean heavy, boolean light) {
        if (!heavy && !light) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Allow at least one of heavy or light work.");
        }
    }

    private EmployeeResponse toResponse(Employee e, LoginAccount account, WorkQueue queueRow) {
        boolean active = account != null && account.getStatus() == AccountStatus.ACTIVE;
        return new EmployeeResponse(
                e.getId(),
                e.getFullName(),
                account != null ? account.getEmail() : null,
                e.getAge(),
                e.getAvailability(),
                e.getWorkState(),
                queueRow != null ? queueRow.getPosition() : null,
                active,
                e.isCanHeavy(),
                e.isCanLight());
    }
}
