package com.swa.workalloc.allocation;

import com.swa.workalloc.employee.Employee;
import com.swa.workalloc.employee.EmployeeRepository;
import com.swa.workalloc.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/queue")
@Tag(name = "Admin: Queue")
public class QueueAdminController {

    private final QueueService queueService;
    private final EmployeeRepository employees;

    public QueueAdminController(QueueService queueService, EmployeeRepository employees) {
        this.queueService = queueService;
        this.employees = employees;
    }

    @GetMapping
    @Operation(summary = "Current queue order with each person's state")
    public List<QueueEntryResponse> queue() {
        Long organizationId = CurrentUser.get().organizationId();
        return queueService.orderedQueue(organizationId).stream()
                .map(q -> {
                    Employee e = employees.findById(q.getEmployeeId()).orElse(null);
                    if (e == null) {
                        return null;
                    }
                    return new QueueEntryResponse(q.getPosition(), e.getId(), e.getFullName(), e.getAge(),
                            e.getAvailability(), e.getWorkState());
                })
                .filter(entry -> entry != null)
                .toList();
    }
}
