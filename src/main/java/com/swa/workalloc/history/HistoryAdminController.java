package com.swa.workalloc.history;

import com.swa.workalloc.security.CurrentUser;
import com.swa.workalloc.task.TaskStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin: History and dashboard")
public class HistoryAdminController {

    private final HistoryService historyService;

    public HistoryAdminController(HistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping("/allocations")
    @Operation(summary = "Allocation history, filtered by employee/status/dates, paged")
    public Page<AllocationResponse> allocations(
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            Pageable pageable) {
        return historyService.adminHistory(
                CurrentUser.get().organizationId(), employeeId, status, from, to, pageable);
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Counts: pending, in progress, completed, people free, on leave")
    public DashboardResponse dashboard() {
        return historyService.dashboard(CurrentUser.get().organizationId());
    }
}
