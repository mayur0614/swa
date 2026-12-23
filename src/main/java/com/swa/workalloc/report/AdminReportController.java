package com.swa.workalloc.report;

import com.swa.workalloc.security.CurrentUser;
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
@RequestMapping("/api/admin/reports")
@Tag(name = "Admin: Reports")
public class AdminReportController {

    private final ReportService reports;

    public AdminReportController(ReportService reports) {
        this.reports = reports;
    }

    /** All filters are optional. from and to are dates such as 2026-12-31 (India time, both included). */
    @GetMapping("/tasks.xlsx")
    public ResponseEntity<byte[]> tasks(
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) Long facultyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "START") ReportDateField dateField,
            @RequestParam(defaultValue = "ALL") ReportOutcome outcome) {
        byte[] file = reports.excel(CurrentUser.get().organizationId(),
                new ReportFilter(employeeId, facultyId, from, to, dateField, outcome));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"task-report.xlsx\"")
                .body(file);
    }
}
