package com.swa.workalloc.task;

import com.swa.workalloc.employee.EmployeeSummary;
import java.time.Instant;
import java.util.List;

public record TaskResponse(
        Long taskId,
        String title,
        String description,
        WorkType workType,
        TaskStatus status,
        Long facultyId,
        String facultyName,
        Instant startAt,
        Instant dueAt,
        EmployeeSummary assignedTo,
        List<TaskRejection> rejections) {
}
