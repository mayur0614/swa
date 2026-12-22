package com.swa.workalloc.employee;

import jakarta.validation.constraints.NotNull;

public record AvailabilityUpdateRequest(@NotNull(message = "availability is required") Availability availability) {
}
