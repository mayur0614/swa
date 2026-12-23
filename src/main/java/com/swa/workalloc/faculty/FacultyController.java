package com.swa.workalloc.faculty;

import com.swa.workalloc.security.CurrentUser;
import com.swa.workalloc.task.TaskRepository;
import com.swa.workalloc.task.TaskResponse;
import com.swa.workalloc.task.TaskViews;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Read-only view for the faculty Android app: only the tasks that name the logged-in faculty member. */
@RestController
@RequestMapping("/api/faculty")
@Tag(name = "Faculty")
public class FacultyController {

    private final FacultyService service;
    private final TaskRepository tasks;
    private final TaskViews views;

    public FacultyController(FacultyService service, TaskRepository tasks, TaskViews views) {
        this.service = service;
        this.tasks = tasks;
        this.views = views;
    }

    @GetMapping("/tasks")
    public List<TaskResponse> tasks() {
        CurrentUser user = CurrentUser.get();
        Faculty me = service.findByAccount(user.userId());
        return views.views(tasks.findByOrganizationIdAndFacultyIdOrderByIdDesc(user.organizationId(), me.getId()), true);
    }
}
