package com.swa.workalloc.task;

import com.swa.workalloc.allocation.Allocation;
import com.swa.workalloc.allocation.AllocationRepository;
import com.swa.workalloc.allocation.AllocationService;
import com.swa.workalloc.common.ApiException;
import com.swa.workalloc.employee.Employee;
import com.swa.workalloc.employee.EmployeeService;
import com.swa.workalloc.employee.EmployeeSummary;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** M7, the user's half: see and complete only their own current task. */
@Service
public class TaskUserService {

    private final EmployeeService employeeService;
    private final TaskRepository tasks;
    private final AllocationRepository allocations;
    private final AllocationService allocationService;

    public TaskUserService(EmployeeService employeeService, TaskRepository tasks, AllocationRepository allocations,
                            AllocationService allocationService) {
        this.employeeService = employeeService;
        this.tasks = tasks;
        this.allocations = allocations;
        this.allocationService = allocationService;
    }

    @Transactional(readOnly = true)
    public CurrentTaskResponse current(Long organizationId, Long accountId) {
        Employee employee = employeeService.findByAccount(organizationId, accountId);
        Allocation allocation = allocations.findFirstByEmployeeIdAndCompletedAtIsNull(employee.getId()).orElse(null);
        if (allocation == null) {
            return new CurrentTaskResponse(null);
        }
        Task task = tasks.findById(allocation.getTaskId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not found."));
        return new CurrentTaskResponse(toResponse(task, employee));
    }

    @Transactional
    public TaskResponse complete(Long organizationId, Long accountId, Long taskId) {
        Employee employee = employeeService.findByAccount(organizationId, accountId);
        Task task = tasks.findByIdAndOrganizationId(taskId, organizationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not found."));

        Allocation allocation = allocations.findByTaskId(taskId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "This task has not been assigned yet."));
        if (!allocation.getEmployeeId().equals(employee.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You are not allowed to do this.");
        }

        Task completed = allocationService.completeTask(task);
        return toResponse(completed, employee);
    }

    private TaskResponse toResponse(Task task, Employee employee) {
        EmployeeSummary summary = new EmployeeSummary(employee.getId(), employee.getFullName(), employee.getAge());
        return new TaskResponse(task.getId(), task.getTitle(), task.getWorkType(), task.getStatus(), summary);
    }
}
