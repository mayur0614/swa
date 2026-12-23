package com.swa.workalloc.employee;

/** One row of the admin employee list / detail view. queuePlace is null once the employee is deactivated. */
public record EmployeeResponse(
        Long id,
        String fullName,
        String email,
        int age,
        Availability availability,
        WorkState workState,
        Long queuePlace,
        boolean active,
        boolean canHeavy,
        boolean canLight) {
}
