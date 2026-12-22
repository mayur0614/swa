package com.swa.workalloc.employee;

import com.swa.workalloc.leave.LeaveService;
import com.swa.workalloc.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/employees")
@Tag(name = "Admin: Employees")
public class EmployeeAdminController {

    private final EmployeeService employeeService;
    private final LeaveService leaveService;

    public EmployeeAdminController(EmployeeService employeeService, LeaveService leaveService) {
        this.employeeService = employeeService;
        this.leaveService = leaveService;
    }

    @PostMapping
    @Operation(summary = "Add an employee (name, email, temporary password, date of birth)")
    public ResponseEntity<EmployeeResponse> create(@Valid @RequestBody EmployeeCreateRequest request) {
        CurrentUser admin = CurrentUser.get();
        EmployeeResponse created = employeeService.create(admin.organizationId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    @Operation(summary = "List employees with age, availability, work state and queue place")
    public List<EmployeeResponse> list() {
        return employeeService.list(CurrentUser.get().organizationId());
    }

    @GetMapping("/{id}")
    @Operation(summary = "View one employee")
    public EmployeeResponse get(@PathVariable Long id) {
        return employeeService.get(CurrentUser.get().organizationId(), id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update one employee's name or date of birth")
    public EmployeeResponse update(@PathVariable Long id, @Valid @RequestBody EmployeeUpdateRequest request) {
        return employeeService.update(CurrentUser.get().organizationId(), id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Deactivate an employee (history is kept)")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        employeeService.deactivate(CurrentUser.get().organizationId(), id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/availability")
    @Operation(summary = "Set AVAILABLE or ON_LEAVE")
    public EmployeeResponse setAvailability(@PathVariable Long id,
                                             @Valid @RequestBody AvailabilityUpdateRequest request) {
        CurrentUser admin = CurrentUser.get();
        return leaveService.setAvailability(admin.organizationId(), id, request.availability(), admin.userId());
    }
}
