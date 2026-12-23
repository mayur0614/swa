package com.swa.workalloc.faculty;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FacultyCreateRequest(
        @NotBlank(message = "full name is required") @Size(max = 100) String fullName,
        @NotBlank(message = "email is required") @Email(message = "must be a valid email") String email,
        @NotBlank(message = "temporary password is required")
        @Size(min = 8, max = 100, message = "must be at least 8 characters") String temporaryPassword) {
}
