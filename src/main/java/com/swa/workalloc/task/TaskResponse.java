package com.swa.workalloc.task;

import com.swa.workalloc.employee.EmployeeSummary;

public record TaskResponse(
        Long taskId,
        String title,
        WorkType workType,
        TaskStatus status,
        EmployeeSummary assignedTo) {
}
