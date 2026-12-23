package com.swa.workalloc.employee;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record EmployeeUpdateRequest(
        @NotBlank(message = "full name is required") @Size(max = 100) String fullName,
        @NotNull(message = "date of birth is required") @Past(message = "must be in the past") LocalDate dateOfBirth,
        Boolean canHeavy, // leave out to keep the current value
        Boolean canLight) {
}
