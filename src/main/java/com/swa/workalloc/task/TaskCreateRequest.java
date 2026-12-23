package com.swa.workalloc.task;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;

/** employeeId is optional: leave it out to use the queue. Times look like 2026-12-24T10:00:00+05:30. */
public record TaskCreateRequest(
        @NotBlank(message = "title is required") @Size(max = 150) String title,
        @NotBlank(message = "description is required") @Size(max = 2000) String description,
        @NotNull(message = "facultyId is required") Long facultyId,
        @NotNull(message = "startAt is required") OffsetDateTime startAt,
        @NotNull(message = "dueAt is required") OffsetDateTime dueAt,
        @NotNull(message = "workType is required, must be HEAVY or LIGHT") WorkType workType,
        Long employeeId) {
}
