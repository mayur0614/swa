package com.swa.workalloc.allocation;

import com.swa.workalloc.account.AccountStatus;
import com.swa.workalloc.account.LoginAccountRepository;
import com.swa.workalloc.common.ApiException;
import com.swa.workalloc.employee.Availability;
import com.swa.workalloc.employee.Employee;
import com.swa.workalloc.employee.EmployeeRepository;
import com.swa.workalloc.employee.WorkState;
import com.swa.workalloc.organization.Organization;
import com.swa.workalloc.organization.OrganizationRepository;
import com.swa.workalloc.task.Task;
import com.swa.workalloc.task.TaskRepository;
import com.swa.workalloc.task.TaskStatus;
import com.swa.workalloc.task.WorkType;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * All task state changes. Every public method locks the organization first, so two requests
 * cannot give work to the same employee.
 */
@Service
public class AllocationService {

    private final OrganizationRepository organizations;
    private final WorkQueueRepository workQueue;
    private final EmployeeRepository employees;
    private final TaskRepository tasks;
    private final AllocationRepository allocations;
    private final QueueService queueService;
    private final LoginAccountRepository accounts;

    public AllocationService(OrganizationRepository organizations, WorkQueueRepository workQueue,
                             EmployeeRepository employees, TaskRepository tasks, AllocationRepository allocations,
                             QueueService queueService, LoginAccountRepository accounts) {
        this.organizations = organizations;
        this.workQueue = workQueue;
        this.employees = employees;
        this.tasks = tasks;
        this.allocations = allocations;
        this.queueService = queueService;
        this.accounts = accounts;
    }

    /** Saves a new task and offers it to the chosen employee, or to the next suitable one in the queue. */
    @Transactional
    public Task createAndAllocate(Task task, Long employeeId) {
        Organization org = lock(task.getOrganizationId());
        task.setStatus(TaskStatus.PENDING);
        task.setCreatedAt(Instant.now());
        task = tasks.save(task);
        if (employeeId == null) {
            tryAssign(task, org);
        } else {
            give(task, suitableEmployee(org.getId(), employeeId, task.getWorkType()));
        }
        return task;
    }

    /** Admin picks (or changes) the employee of a task that has not been accepted yet. */
    @Transactional
    public Task assignTo(Long organizationId, Long taskId, Long employeeId) {
        lock(organizationId);
        Task task = findTask(organizationId, taskId);
        if (task.getStatus() != TaskStatus.PENDING && task.getStatus() != TaskStatus.ASSIGNED) {
            throw new ApiException(HttpStatus.CONFLICT, "Only a task that is not yet accepted can be reassigned.");
        }
        Allocation current = allocations.findByTaskIdAndRejectedAtIsNull(taskId).orElse(null);
        if (current != null && current.getEmployeeId().equals(employeeId)) {
            throw new ApiException(HttpStatus.CONFLICT, "This employee already has this task.");
        }
        Employee next = suitableEmployee(organizationId, employeeId, task.getWorkType());
        if (current != null) {
            withdraw(current, task);
        }
        give(task, next);
        assignAllPending(organizationId);
        return task;
    }

    @Transactional
    public Task accept(Long organizationId, Long employeeId, Long taskId) {
        lock(organizationId);
        Task task = findTask(organizationId, taskId);
        Allocation allocation = offerFor(task, employeeId);
        allocation.setAcceptedAt(Instant.now());
        task.setStatus(TaskStatus.IN_PROGRESS);
        return task;
    }

    /** The task goes to the next suitable employee who has not rejected it. */
    @Transactional
    public Task reject(Long organizationId, Long employeeId, Long taskId, String reason) {
        lock(organizationId);
        Task task = findTask(organizationId, taskId);
        Allocation allocation = offerFor(task, employeeId);
        allocation.setRejectedAt(Instant.now());
        allocation.setRejectReason(reason);
        allocations.saveAndFlush(allocation);
        task.setStatus(TaskStatus.PENDING);
        free(employeeId);
        queueService.moveToTail(employeeId, organizationId);
        assignAllPending(organizationId);
        return task;
    }

    /** employeeId is null when an admin completes the task on behalf of the employee. */
    @Transactional
    public Task complete(Long organizationId, Long taskId, Long employeeId) {
        lock(organizationId);
        Task task = findTask(organizationId, taskId);
        if (task.getStatus() == TaskStatus.COMPLETED) {
            throw new ApiException(HttpStatus.CONFLICT, "This task is already completed.");
        }
        Allocation allocation = allocations.findByTaskIdAndRejectedAtIsNull(taskId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "This task has not been assigned yet."));
        if (employeeId != null) {
            if (!allocation.getEmployeeId().equals(employeeId)) {
                throw new ApiException(HttpStatus.FORBIDDEN, "You are not allowed to do this.");
            }
            if (task.getStatus() != TaskStatus.IN_PROGRESS) {
                throw new ApiException(HttpStatus.CONFLICT, "Accept the task before completing it.");
            }
        }
        allocation.setCompletedAt(Instant.now());
        task.setStatus(TaskStatus.COMPLETED);
        free(allocation.getEmployeeId());
        queueService.moveToTail(allocation.getEmployeeId(), organizationId);
        assignAllPending(organizationId);
        return task;
    }

    /** Takes back an unanswered task from an employee who is being deactivated. */
    @Transactional
    public void withdrawUnanswered(Long organizationId, Long employeeId) {
        lock(organizationId);
        allocations.findFirstByEmployeeIdAndCompletedAtIsNullAndRejectedAtIsNull(employeeId)
                .filter(a -> a.getAcceptedAt() == null)
                .ifPresent(a -> {
                    withdraw(a, findTask(organizationId, a.getTaskId()));
                    assignAllPending(organizationId);
                });
    }

    @Transactional
    public void assignPendingTasks(Long organizationId) {
        lock(organizationId);
        assignAllPending(organizationId);
    }

    private void assignAllPending(Long organizationId) {
        Organization org = lock(organizationId);
        for (Task task : tasks.findByOrganizationIdAndStatusOrderByIdAsc(organizationId, TaskStatus.PENDING)) {
            tryAssign(task, org);
        }
    }

    private void tryAssign(Task task, Organization org) {
        for (WorkQueue place : workQueue.findByOrganizationIdOrderByPositionAsc(org.getId())) {
            Employee candidate = employees.findById(place.getEmployeeId()).orElse(null);
            if (candidate == null
                    || candidate.getAvailability() != Availability.AVAILABLE
                    || candidate.getWorkState() != WorkState.FREE
                    || !canDo(candidate, task.getWorkType())
                    || allocations.existsByTaskIdAndEmployeeIdAndRejectedAtIsNotNull(task.getId(), candidate.getId())) {
                continue;
            }
            give(task, candidate);
            return;
        }
        // nobody free and suitable right now: the task stays PENDING
    }

    private Employee suitableEmployee(Long organizationId, Long employeeId, WorkType workType) {
        Employee employee = employees.findByIdAndOrganizationId(employeeId, organizationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Employee not found."));
        boolean active = accounts.findById(employee.getAccountId())
                .map(a -> a.getStatus() == AccountStatus.ACTIVE).orElse(false);
        if (!active || employee.getAvailability() != Availability.AVAILABLE
                || employee.getWorkState() != WorkState.FREE) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "This employee is not free right now.");
        }
        if (!canDo(employee, workType)) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "This employee is not set up for " + workType + " work.");
        }
        return employee;
    }

    private void give(Task task, Employee employee) {
        employee.setWorkState(WorkState.BUSY);
        employees.save(employee);
        task.setStatus(TaskStatus.ASSIGNED);
        tasks.save(task);
        Allocation allocation = new Allocation();
        allocation.setOrganizationId(task.getOrganizationId());
        allocation.setTaskId(task.getId());
        allocation.setEmployeeId(employee.getId());
        allocation.setAllocatedAt(Instant.now());
        allocations.save(allocation);
    }

    private void withdraw(Allocation allocation, Task task) {
        allocations.delete(allocation);
        allocations.flush(); // free the unique slot before a new row is inserted
        task.setStatus(TaskStatus.PENDING);
        free(allocation.getEmployeeId());
    }

    private Allocation offerFor(Task task, Long employeeId) {
        Allocation allocation = allocations.findByTaskIdAndRejectedAtIsNull(task.getId())
                .filter(a -> a.getEmployeeId().equals(employeeId))
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "This task is not assigned to you."));
        if (task.getStatus() != TaskStatus.ASSIGNED) {
            throw new ApiException(HttpStatus.CONFLICT, "You have already responded to this task.");
        }
        return allocation;
    }

    private void free(Long employeeId) {
        employees.findById(employeeId).ifPresent(e -> e.setWorkState(WorkState.FREE));
    }

    private Task findTask(Long organizationId, Long taskId) {
        return tasks.findByIdAndOrganizationId(taskId, organizationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not found."));
    }

    private Organization lock(Long organizationId) {
        return organizations.lockById(organizationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not found."));
    }

    private boolean canDo(Employee employee, WorkType workType) {
        return workType == WorkType.HEAVY ? employee.isCanHeavy() : employee.isCanLight();
    }
}
