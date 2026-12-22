package com.swa.workalloc.allocation;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkQueueRepository extends JpaRepository<WorkQueue, Long> {

    List<WorkQueue> findByOrganizationIdOrderByPositionAsc(Long organizationId);

    Optional<WorkQueue> findByEmployeeId(Long employeeId);

    void deleteByEmployeeId(Long employeeId);

    @Query("select coalesce(max(w.position), 0) from WorkQueue w where w.organizationId = :orgId")
    long findMaxPosition(@Param("orgId") Long orgId);

    // Only an employee who still has a queue place counts as active for the dashboard - a
    // deactivated employee has no row here even if their old availability/workState lingers.
    @Query("""
            select count(e) from Employee e, WorkQueue q
            where q.employeeId = e.id
              and e.organizationId = :orgId
              and e.availability = com.swa.workalloc.employee.Availability.AVAILABLE
              and e.workState = com.swa.workalloc.employee.WorkState.FREE
            """)
    long countFree(@Param("orgId") Long orgId);

    @Query("""
            select count(e) from Employee e, WorkQueue q
            where q.employeeId = e.id
              and e.organizationId = :orgId
              and e.availability = com.swa.workalloc.employee.Availability.ON_LEAVE
            """)
    long countOnLeave(@Param("orgId") Long orgId);
}
