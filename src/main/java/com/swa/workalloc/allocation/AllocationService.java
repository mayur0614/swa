package com.swa.workalloc.allocation;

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
import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The allocation engine (M6). Runs whenever a task is created, a task is completed, or an
 * employee returns from leave - always inside one transaction that holds the organization's
 * lock for its whole length, so two requests for the same organization can never pick the
 * same free person (see {@link OrganizationRepository#lockById}).
 *
 * <p>Age rule: each organization has one {@code ageThreshold} (default 40). A HEAVY task can
 * only go to someone whose age is at or under the threshold; a LIGHT task can only go to
 * someone strictly over it. The two pools never overlap, which is what lets the engine skip an
 * unsuitable front-of-queue person without ever reshuffling anyone's place in line.
 */
@Service
public class AllocationService {

    private final OrganizationRepository organizations;
    private final WorkQueueRepository workQueue;
    private final EmployeeRepository employees;
    private final TaskRepository tasks;
    private final AllocationRepository allocations;
    private final QueueService queueService;

    public AllocationService(OrganizationRepository organizations, WorkQueueRepository workQueue,
                              EmployeeRepository employees, TaskRepository tasks,
                              AllocationRepository allocations, QueueService queueService) {
        this.organizations = organizations;
        this.workQueue = workQueue;
        this.employees = employees;
        this.tasks = tasks;
        this.allocations = allocations;
        this.queueService = queueService;
    }

    /** Creates the task as PENDING, then immediately tries to hand it to someone. */
    @Transactional
    public TaskAllocationOutcome createAndAllocate(Long organizationId, String title, WorkType workType,
                                                    Long createdBy) {
        Organization org = lockOrganization(organizationId);

        Task task = new Task();
        task.setOrganizationId(organizationId);
        task.setTitle(title);
        task.setWorkType(workType);
        task.setStatus(TaskStatus.PENDING);
        task.setCreatedBy(createdBy);
        task = tasks.save(task);

        Employee assigned = tryAssign(task, org);
        return new TaskAllocationOutcome(task, assigned);
    }

    /**
     * Re-tries every PENDING task, oldest first. Called after a task finishes (frees its
     * person) and after an employee returns from leave.
     */
    @Transactional
    public void assignPendingTasks(Long organizationId) {
        Organization org = lockOrganization(organizationId);
        List<Task> pending = tasks.findByOrganizationIdAndStatusOrderByIdAsc(organizationId, TaskStatus.PENDING);
        for (Task task : pending) {
            tryAssign(task, org);
        }
    }

    /**
     * Completes a task that is currently IN_PROGRESS: frees its person, sends them to the
     * back of the queue, and immediately tries to hand out waiting work. Used by both the
     * admin force-complete path and the user's own "mark completed" path - callers are
     * responsible for checking the caller is allowed to complete this particular task.
     */
    @Transactional
    public Task completeTask(Task task) {
        Organization org = lockOrganization(task.getOrganizationId());

        if (task.getStatus() == TaskStatus.COMPLETED) {
            throw new ApiException(HttpStatus.CONFLICT, "This task is already completed.");
        }
        if (task.getStatus() == TaskStatus.PENDING) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "This task has not been assigned yet.");
        }

        Allocation allocation = allocations.findByTaskId(task.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "This task has no allocation record."));
        allocation.setCompletedAt(Instant.now());
        allocations.save(allocation);

        task.setStatus(TaskStatus.COMPLETED);
        tasks.save(task);

        Employee employee = employees.findById(allocation.getEmployeeId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not found."));
        employee.setWorkState(WorkState.FREE);
        employees.save(employee);
        queueService.moveToTail(employee.getId(), org.getId());

        List<Task> pending = tasks.findByOrganizationIdAndStatusOrderByIdAsc(org.getId(), TaskStatus.PENDING);
        for (Task waiting : pending) {
            tryAssign(waiting, org);
        }
        return task;
    }

    private Organization lockOrganization(Long organizationId) {
        return organizations.lockById(organizationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not found."));
    }

    /** One pass over the queue, in order, for one task. Returns who got it, or null. */
    private Employee tryAssign(Task task, Organization org) {
        List<WorkQueue> ordered = workQueue.findByOrganizationIdOrderByPositionAsc(org.getId());
        for (WorkQueue place : ordered) {
            Employee candidate = employees.findById(place.getEmployeeId()).orElse(null);
            if (candidate == null) {
                continue;
            }
            if (candidate.getAvailability() != Availability.AVAILABLE || candidate.getWorkState() != WorkState.FREE) {
                continue;
            }
            if (!ageFits(candidate, task.getWorkType(), org.getAgeThreshold())) {
                continue;
            }

            candidate.setWorkState(WorkState.BUSY);
            employees.save(candidate);

            task.setStatus(TaskStatus.IN_PROGRESS);
            tasks.save(task);

            Allocation allocation = new Allocation();
            allocation.setOrganizationId(org.getId());
            allocation.setTaskId(task.getId());
            allocation.setEmployeeId(candidate.getId());
            allocation.setAllocatedAt(Instant.now());
            allocations.save(allocation);

            return candidate;
        }
        return null; // nobody free and suitable right now: task stays PENDING
    }

    private boolean ageFits(Employee employee, WorkType workType, int ageThreshold) {
        int age = Period.between(employee.getDateOfBirth(), LocalDate.now()).getYears();
        return workType == WorkType.HEAVY ? age <= ageThreshold : age > ageThreshold;
    }
}
