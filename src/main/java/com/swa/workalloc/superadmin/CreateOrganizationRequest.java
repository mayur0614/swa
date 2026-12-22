package com.swa.workalloc.superadmin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** ageThreshold is optional; it defaults to 40, the same as the database column. */
public record CreateOrganizationRequest(
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Size(max = 30) String code,
        @Positive Integer ageThreshold) {}
