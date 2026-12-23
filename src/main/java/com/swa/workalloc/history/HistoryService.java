package com.swa.workalloc.history;

import com.swa.workalloc.allocation.Allocation;
import com.swa.workalloc.allocation.AllocationRepository;
import com.swa.workalloc.allocation.WorkQueueRepository;
import com.swa.workalloc.employee.Employee;
import com.swa.workalloc.employee.EmployeeService;
import com.swa.workalloc.task.TaskRepository;
import com.swa.workalloc.task.TaskStatus;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** M8: allocation history (admin, filtered and paged), own history (user) and the dashboard counts. */
@Service
public class HistoryService {

    private final AllocationRepository allocations;
    private final TaskRepository tasks;
    private final WorkQueueRepository workQueue;
    private final EmployeeService employeeService;

    public HistoryService(AllocationRepository allocations, TaskRepository tasks, WorkQueueRepository workQueue,
                           EmployeeService employeeService) {
        this.allocations = allocations;
        this.tasks = tasks;
        this.workQueue = workQueue;
        this.employeeService = employeeService;
    }

    @Transactional(readOnly = true)
    public Page<AllocationResponse> adminHistory(Long organizationId, Long employeeId, TaskStatus status,
                                                  Instant from, Instant to, Pageable pageable) {
        Specification<Allocation> spec = (root, query, cb) -> cb.equal(root.get("organizationId"), organizationId);
        if (employeeId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("employeeId"), employeeId));
        }
        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("task").get("status"), status));
        }
        if (from != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("allocatedAt"), from));
        }
        if (to != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("allocatedAt"), to));
        }
        return allocations.findAll(spec, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public List<AllocationResponse> ownHistory(Long organizationId, Long accountId) {
        Employee employee = employeeService.findByAccount(organizationId, accountId);
        return allocations.findByEmployeeIdAndCompletedAtIsNotNullOrderByCompletedAtDesc(employee.getId())
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public DashboardResponse dashboard(Long organizationId) {
        long pending = tasks.countByOrganizationIdAndStatus(organizationId, TaskStatus.PENDING);
        long awaiting = tasks.countByOrganizationIdAndStatus(organizationId, TaskStatus.ASSIGNED);
        long inProgress = tasks.countByOrganizationIdAndStatus(organizationId, TaskStatus.IN_PROGRESS);
        long completed = tasks.countByOrganizationIdAndStatus(organizationId, TaskStatus.COMPLETED);
        long free = workQueue.countFree(organizationId);
        long onLeave = workQueue.countOnLeave(organizationId);
        return new DashboardResponse(pending, awaiting, inProgress, completed, free, onLeave);
    }

    private AllocationResponse toResponse(Allocation a) {
        var task = a.getTask();
        var employee = a.getEmployee();
        return new AllocationResponse(
                a.getId(),
                a.getTaskId(),
                task != null ? task.getTitle() : null,
                task != null ? task.getWorkType() : null,
                task != null ? task.getStatus() : null,
                a.getEmployeeId(),
                employee != null ? employee.getFullName() : null,
                a.getAllocatedAt(),
                a.getCompletedAt(),
                a.getAcceptedAt(),
                a.getRejectedAt(),
                a.getRejectReason());
    }
}
