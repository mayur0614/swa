package com.swa.workalloc.history;

import com.swa.workalloc.task.TaskStatus;
import com.swa.workalloc.task.WorkType;
import java.time.Instant;

public record AllocationResponse(
        Long allocationId,
        Long taskId,
        String title,
        WorkType workType,
        TaskStatus status,
        Long employeeId,
        String employeeName,
        Instant allocatedAt,
        Instant completedAt,
        Instant acceptedAt,
        Instant rejectedAt,
        String rejectReason) {
}
