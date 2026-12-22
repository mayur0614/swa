package com.swa.workalloc.employee;

public record UserProfileResponse(String name, int age, Availability availability, Long queuePlace) {
}
