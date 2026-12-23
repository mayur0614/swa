package com.swa.workalloc.employee;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record EmployeeCreateRequest(
        @NotBlank(message = "full name is required") @Size(max = 100) String fullName,
        @NotBlank(message = "email is required") @Email(message = "must be a valid email") String email,
        @NotBlank(message = "temporary password is required")
        @Size(min = 8, max = 100, message = "must be at least 8 characters") String temporaryPassword,
        @NotNull(message = "date of birth is required") @Past(message = "must be in the past") LocalDate dateOfBirth,
        @NotNull(message = "canHeavy is required") Boolean canHeavy,
        @NotNull(message = "canLight is required") Boolean canLight) {
}
