package com.swa.workalloc.employee;

/** The small "who got it" shape embedded in task and allocation responses. */
public record EmployeeSummary(Long id, String name, int age) {
}
