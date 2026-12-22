package com.swa.workalloc.allocation;

import com.swa.workalloc.employee.Employee;
import com.swa.workalloc.task.Task;

/** What happened when a task was created or re-tried: the task, and who (if anyone) got it. */
public record TaskAllocationOutcome(Task task, Employee assignedEmployee) {
}
