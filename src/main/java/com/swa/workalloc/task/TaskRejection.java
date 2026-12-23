package com.swa.workalloc.task;

import java.time.Instant;

public record TaskRejection(String employeeName, String reason, Instant rejectedAt) {
}
