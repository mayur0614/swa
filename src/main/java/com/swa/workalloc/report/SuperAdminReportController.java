package com.swa.workalloc.report;

import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/super/reports")
@Tag(name = "Super admin: Reports")
public class SuperAdminReportController {

    private final ReportService reports;

    public SuperAdminReportController(ReportService reports) {
        this.reports = reports;
    }

    /** All filters are optional. from and to are dates such as 2026-12-31 (India time, both included). */
    @GetMapping("/tasks.xlsx")
    public ResponseEntity<byte[]> tasks(
            @RequestParam Long organizationId,
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) Long facultyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "START") ReportDateField dateField,
            @RequestParam(defaultValue = "ALL") ReportOutcome outcome) {
        byte[] file = reports.excel(organizationId,
                new ReportFilter(employeeId, facultyId, from, to, dateField, outcome));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"task-report.xlsx\"")
                .body(file);
    }
}
