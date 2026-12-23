package com.swa.workalloc.faculty;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FacultyUpdateRequest(
        @NotBlank(message = "full name is required") @Size(max = 100) String fullName,
        @NotBlank(message = "email is required") @Email(message = "must be a valid email") String email) {
}
