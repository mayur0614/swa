package com.swa.workalloc.allocation;

import com.swa.workalloc.employee.Employee;
import com.swa.workalloc.task.Task;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One record of "this task went to this person". taskId/employeeId are the columns actually
 * written; the {@code task}/{@code employee} associations are read-only mirrors of the same
 * columns, kept only so history queries can filter and sort by task status or employee without
 * an extra round trip per row.
 */
@Entity
@Table(name = "allocation")
@Getter
@Setter
@NoArgsConstructor
public class Allocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long organizationId;

    @Column(name = "task_id")
    private Long taskId;

    @Column(name = "employee_id")
    private Long employeeId;

    private Instant allocatedAt;
    private Instant completedAt;
    private Instant acceptedAt;
    private Instant rejectedAt;
    private String rejectReason;

    // Read-only mirror of the same task_id column as the plain field above - Hibernate
    // requires the explicit @Column names above to match these @JoinColumn names exactly,
    // or it treats them as two different logical columns mapped to one physical column
    // and refuses to start ("DuplicateMappingException: ... referred to by multiple
    // logical column names").
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id", insertable = false, updatable = false)
    private Task task;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", insertable = false, updatable = false)
    private Employee employee;
}
