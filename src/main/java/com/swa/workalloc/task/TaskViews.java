package com.swa.workalloc.task;

import com.swa.workalloc.allocation.Allocation;
import com.swa.workalloc.allocation.AllocationRepository;
import com.swa.workalloc.employee.Employee;
import com.swa.workalloc.employee.EmployeeRepository;
import com.swa.workalloc.employee.EmployeeSummary;
import com.swa.workalloc.faculty.Faculty;
import com.swa.workalloc.faculty.FacultyRepository;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Builds API responses for tasks. Rejection reasons are included for admins and faculty only. */
@Component
public class TaskViews {

    private final AllocationRepository allocations;
    private final EmployeeRepository employees;
    private final FacultyRepository faculty;

    public TaskViews(AllocationRepository allocations, EmployeeRepository employees, FacultyRepository faculty) {
        this.allocations = allocations;
        this.employees = employees;
        this.faculty = faculty;
    }

    public TaskResponse view(Task task, boolean withRejections) {
        return views(List.of(task), withRejections).get(0);
    }

    public List<TaskResponse> views(List<Task> found, boolean withRejections) {
        List<Allocation> rows = allocations.findByTaskIdIn(found.stream().map(Task::getId).toList());
        Map<Long, Employee> people = employees
                .findAllById(rows.stream().map(Allocation::getEmployeeId).distinct().toList())
                .stream().collect(Collectors.toMap(Employee::getId, Function.identity()));
        Map<Long, String> facultyNames = faculty
                .findAllById(found.stream().map(Task::getFacultyId).filter(id -> id != null).distinct().toList())
                .stream().collect(Collectors.toMap(Faculty::getId, Faculty::getFullName));
        Map<Long, List<Allocation>> byTask = rows.stream().collect(Collectors.groupingBy(Allocation::getTaskId));

        return found.stream().map(t -> {
            List<Allocation> mine = byTask.getOrDefault(t.getId(), List.of());
            EmployeeSummary assignee = mine.stream()
                    .filter(a -> a.getRejectedAt() == null)
                    .findFirst()
                    .map(a -> people.get(a.getEmployeeId()))
                    .map(e -> new EmployeeSummary(e.getId(), e.getFullName(), e.getAge()))
                    .orElse(null);
            List<TaskRejection> rejections = !withRejections ? List.of() : mine.stream()
                    .filter(a -> a.getRejectedAt() != null)
                    .map(a -> new TaskRejection(people.get(a.getEmployeeId()).getFullName(),
                            a.getRejectReason(), a.getRejectedAt()))
                    .toList();
            return new TaskResponse(t.getId(), t.getTitle(), t.getDescription(), t.getWorkType(), t.getStatus(),
                    t.getFacultyId(), t.getFacultyId() == null ? null : facultyNames.get(t.getFacultyId()),
                    t.getStartAt(), t.getDueAt(), assignee, rejections);
        }).toList();
    }
}
