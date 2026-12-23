package com.swa.workalloc.task;

import jakarta.validation.constraints.NotNull;

public record TaskAssignRequest(@NotNull(message = "employeeId is required") Long employeeId) {
}
