package com.swa.workalloc.task;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TaskRejectRequest(@NotBlank(message = "reason is required") @Size(max = 500) String reason) {
}
