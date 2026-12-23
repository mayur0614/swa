package com.swa.workalloc.report;

import java.time.LocalDate;

public record ReportFilter(Long employeeId, Long facultyId, LocalDate from, LocalDate to,
                           ReportDateField dateField, ReportOutcome outcome) {
}
