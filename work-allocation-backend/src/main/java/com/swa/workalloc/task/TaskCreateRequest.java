package com.swa.workalloc.task;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TaskCreateRequest(
        @NotBlank(message = "title is required") @Size(max = 150) String title,
        @NotNull(message = "workType is required, must be HEAVY or LIGHT") WorkType workType) {
}
