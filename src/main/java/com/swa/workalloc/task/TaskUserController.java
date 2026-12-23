package com.swa.workalloc.task;

import com.swa.workalloc.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user/tasks")
@Tag(name = "User: Tasks")
public class TaskUserController {

    private final TaskUserService taskUserService;

    public TaskUserController(TaskUserService taskUserService) {
        this.taskUserService = taskUserService;
    }

    @GetMapping("/current")
    @Operation(summary = "Own current task, or empty")
    public CurrentTaskResponse current() {
        CurrentUser user = CurrentUser.get();
        return taskUserService.current(user.organizationId(), user.userId());
    }

    @PutMapping("/{id}/accept")
    public TaskResponse accept(@PathVariable Long id) {
        CurrentUser user = CurrentUser.get();
        return taskUserService.accept(user.organizationId(), user.userId(), id);
    }

    @PutMapping("/{id}/reject")
    public TaskResponse reject(@PathVariable Long id,
                               @jakarta.validation.Valid
                               @org.springframework.web.bind.annotation.RequestBody TaskRejectRequest request) {
        CurrentUser user = CurrentUser.get();
        return taskUserService.reject(user.organizationId(), user.userId(), id, request.reason());
    }

    @PutMapping("/{id}/complete")
    @Operation(summary = "Mark own task completed")
    public TaskResponse complete(@PathVariable Long id) {
        CurrentUser user = CurrentUser.get();
        return taskUserService.complete(user.organizationId(), user.userId(), id);
    }
}
