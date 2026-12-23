package com.swa.workalloc.task;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskRepository extends JpaRepository<Task, Long> {

    Optional<Task> findByIdAndOrganizationId(Long id, Long organizationId);

    List<Task> findByOrganizationIdOrderByIdDesc(Long organizationId);

    List<Task> findByOrganizationIdAndStatusOrderByIdDesc(Long organizationId, TaskStatus status);

    /** Oldest first - the allocation engine always tries the longest-waiting task first. */
    List<Task> findByOrganizationIdAndStatusOrderByIdAsc(Long organizationId, TaskStatus status);

    List<Task> findByOrganizationIdAndFacultyIdOrderByIdDesc(Long organizationId, Long facultyId);
    long countByOrganizationIdAndStatus(Long organizationId, TaskStatus status);
}
