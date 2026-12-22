package com.swa.workalloc.superadmin;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateAdminRequest(@NotBlank @Email @Size(max = 150) String email) {}
