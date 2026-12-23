package com.swa.workalloc.task;

import com.swa.workalloc.allocation.AllocationService;
import com.swa.workalloc.common.ApiException;
import com.swa.workalloc.faculty.FacultyService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaskService {

    private final TaskRepository tasks;
    private final AllocationService allocationService;
    private final FacultyService facultyService;
    private final TaskViews views;

    public TaskService(TaskRepository tasks, AllocationService allocationService, FacultyService facultyService,
                       TaskViews views) {
        this.tasks = tasks;
        this.allocationService = allocationService;
        this.facultyService = facultyService;
        this.views = views;
    }

    @Transactional
    public TaskResponse create(Long organizationId, Long createdBy, TaskCreateRequest request) {
        if (!request.dueAt().isAfter(request.startAt())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "dueAt: must be after startAt.");
        }
        facultyService.requireActive(organizationId, request.facultyId());

        Task task = new Task();
        task.setOrganizationId(organizationId);
        task.setCreatedBy(createdBy);
        task.setTitle(request.title().trim());
        task.setDescription(request.description().trim());
        task.setFacultyId(request.facultyId());
        task.setStartAt(request.startAt().toInstant());
        task.setDueAt(request.dueAt().toInstant());
        task.setWorkType(request.workType());
        return views.view(allocationService.createAndAllocate(task, request.employeeId()), true);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> list(Long organizationId, TaskStatus statusFilter) {
        List<Task> found = statusFilter == null
                ? tasks.findByOrganizationIdOrderByIdDesc(organizationId)
                : tasks.findByOrganizationIdAndStatusOrderByIdDesc(organizationId, statusFilter);
        return views.views(found, true);
    }

    @Transactional
    public TaskResponse assign(Long organizationId, Long taskId, Long employeeId) {
        return views.view(allocationService.assignTo(organizationId, taskId, employeeId), true);
    }

    @Transactional
    public TaskResponse forceComplete(Long organizationId, Long taskId) {
        return views.view(allocationService.complete(organizationId, taskId, null), true);
    }
}
