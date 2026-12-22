package com.swa.workalloc.task;

import com.swa.workalloc.allocation.Allocation;
import com.swa.workalloc.allocation.AllocationRepository;
import com.swa.workalloc.allocation.AllocationService;
import com.swa.workalloc.common.ApiException;
import com.swa.workalloc.employee.Employee;
import com.swa.workalloc.employee.EmployeeRepository;
import com.swa.workalloc.employee.EmployeeSummary;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** M5 (create/list) and the admin half of M7 (force-complete). */
@Service
public class TaskService {

    private final TaskRepository tasks;
    private final AllocationRepository allocations;
    private final EmployeeRepository employees;
    private final AllocationService allocationService;

    public TaskService(TaskRepository tasks, AllocationRepository allocations, EmployeeRepository employees,
                        AllocationService allocationService) {
        this.tasks = tasks;
        this.allocations = allocations;
        this.employees = employees;
        this.allocationService = allocationService;
    }

    @Transactional
    public TaskResponse create(Long organizationId, Long createdBy, TaskCreateRequest request) {
        var outcome = allocationService.createAndAllocate(
                organizationId, request.title().trim(), request.workType(), createdBy);
        EmployeeSummary assignee = outcome.assignedEmployee() == null ? null : toSummary(outcome.assignedEmployee());
        return toResponse(outcome.task(), assignee);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> list(Long organizationId, TaskStatus statusFilter) {
        List<Task> found = statusFilter == null
                ? tasks.findByOrganizationIdOrderByIdDesc(organizationId)
                : tasks.findByOrganizationIdAndStatusOrderByIdDesc(organizationId, statusFilter);
        if (found.isEmpty()) {
            return List.of();
        }

        List<Long> taskIds = found.stream().map(Task::getId).toList();
        Map<Long, Allocation> allocationByTask = allocations.findByTaskIdIn(taskIds).stream()
                .collect(Collectors.toMap(Allocation::getTaskId, Function.identity(), (a, b) -> a));
        Map<Long, Employee> employeeById = employees.findAllById(
                allocationByTask.values().stream().map(Allocation::getEmployeeId).distinct().toList())
                .stream().collect(Collectors.toMap(Employee::getId, Function.identity()));

        return found.stream()
                .map(t -> {
                    Allocation a = allocationByTask.get(t.getId());
                    Employee e = a == null ? null : employeeById.get(a.getEmployeeId());
                    return toResponse(t, e == null ? null : toSummary(e));
                })
                .toList();
    }

    @Transactional
    public TaskResponse forceComplete(Long organizationId, Long taskId) {
        Task task = tasks.findByIdAndOrganizationId(taskId, organizationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not found."));
        Allocation allocationBefore = allocations.findByTaskId(taskId).orElse(null);
        Task completed = allocationService.completeTask(task);
        EmployeeSummary assignee = allocationBefore == null ? null
                : employees.findById(allocationBefore.getEmployeeId()).map(this::toSummary).orElse(null);
        return toResponse(completed, assignee);
    }

    private EmployeeSummary toSummary(Employee e) {
        return new EmployeeSummary(e.getId(), e.getFullName(), e.getAge());
    }

    private TaskResponse toResponse(Task t, EmployeeSummary assignee) {
        return new TaskResponse(t.getId(), t.getTitle(), t.getWorkType(), t.getStatus(), assignee);
    }
}
