package com.swa.workalloc.allocation;

import com.swa.workalloc.employee.Availability;
import com.swa.workalloc.employee.WorkState;

public record QueueEntryResponse(
        Long position,
        Long employeeId,
        String fullName,
        int age,
        Availability availability,
        WorkState workState) {
}
