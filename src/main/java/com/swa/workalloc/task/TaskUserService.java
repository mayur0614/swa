package com.swa.workalloc.task;

import com.swa.workalloc.allocation.AllocationRepository;
import com.swa.workalloc.allocation.AllocationService;
import com.swa.workalloc.employee.Employee;
import com.swa.workalloc.employee.EmployeeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaskUserService {

    private final EmployeeService employeeService;
    private final TaskRepository tasks;
    private final AllocationRepository allocations;
    private final AllocationService allocationService;
    private final TaskViews views;

    public TaskUserService(EmployeeService employeeService, TaskRepository tasks, AllocationRepository allocations,
                           AllocationService allocationService, TaskViews views) {
        this.employeeService = employeeService;
        this.tasks = tasks;
        this.allocations = allocations;
        this.allocationService = allocationService;
        this.views = views;
    }

    /** The task waiting for an answer or being worked on; task is null if there is none. */
    @Transactional(readOnly = true)
    public CurrentTaskResponse current(Long organizationId, Long accountId) {
        Employee employee = employeeService.findByAccount(organizationId, accountId);
        return new CurrentTaskResponse(allocations
                .findFirstByEmployeeIdAndCompletedAtIsNullAndRejectedAtIsNull(employee.getId())
                .flatMap(a -> tasks.findById(a.getTaskId()))
                .map(t -> views.view(t, false))
                .orElse(null));
    }

    @Transactional
    public TaskResponse accept(Long organizationId, Long accountId, Long taskId) {
        Long employeeId = employeeService.findByAccount(organizationId, accountId).getId();
        return views.view(allocationService.accept(organizationId, employeeId, taskId), false);
    }

    @Transactional
    public TaskResponse reject(Long organizationId, Long accountId, Long taskId, String reason) {
        Long employeeId = employeeService.findByAccount(organizationId, accountId).getId();
        Task task = allocationService.reject(organizationId, employeeId, taskId, reason.trim());
        // The task may already belong to someone else, so do not tell this employee who got it.
        TaskResponse v = views.view(task, false);
        return new TaskResponse(v.taskId(), v.title(), v.description(), v.workType(), v.status(), v.facultyId(),
                v.facultyName(), v.startAt(), v.dueAt(), null, v.rejections());
    }

    @Transactional
    public TaskResponse complete(Long organizationId, Long accountId, Long taskId) {
        Long employeeId = employeeService.findByAccount(organizationId, accountId).getId();
        return views.view(allocationService.complete(organizationId, taskId, employeeId), false);
    }
}
