package com.swa.workalloc.allocation;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One employee's place in their organization's work queue. The row's own primary key
 * is the employee id (one place per employee); {@code position} is the fairness order -
 * lower goes first. Leave status never changes this; only joining the queue (employee
 * created), leaving it (employee deactivated) and rotating to the tail (task finished,
 * or the employee returns from leave and tasks are being handed out) change it.
 */
@Entity
@Table(name = "work_queue")
@Getter
@Setter
@NoArgsConstructor
public class WorkQueue {

    @Id
    private Long employeeId;

    private Long organizationId;

    private Long position;
}
