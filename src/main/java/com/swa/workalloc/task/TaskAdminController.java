package com.swa.workalloc.task;

import com.swa.workalloc.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/tasks")
@Tag(name = "Admin: Tasks")
public class TaskAdminController {

    private final TaskService taskService;

    public TaskAdminController(TaskService taskService) {
        this.taskService = taskService;
    }

    @PostMapping
    @Operation(summary = "Create a task (title, HEAVY or LIGHT); allocation runs automatically")
    public ResponseEntity<TaskResponse> create(@Valid @RequestBody TaskCreateRequest request) {
        CurrentUser admin = CurrentUser.get();
        TaskResponse created = taskService.create(admin.organizationId(), admin.userId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    @Operation(summary = "List tasks, optionally filtered by status")
    public List<TaskResponse> list(@RequestParam(required = false) TaskStatus status) {
        return taskService.list(CurrentUser.get().organizationId(), status);
    }

    @PutMapping("/{id}/assign")
    @Operation(summary = "Give a not-yet-accepted task to a chosen employee")
    public TaskResponse assign(@PathVariable Long id, @Valid @RequestBody TaskAssignRequest request) {
        return taskService.assign(CurrentUser.get().organizationId(), id, request.employeeId());
    }

    @PutMapping("/{id}/complete")
    @Operation(summary = "Force-complete a task, whoever it was assigned to")
    public TaskResponse forceComplete(@PathVariable Long id) {
        return taskService.forceComplete(CurrentUser.get().organizationId(), id);
    }
}
