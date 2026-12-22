package com.swa.workalloc.allocation;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Keeps the work_queue table: who is in it, in what order. Callers that also need to
 * keep the engine fair must already hold the organization lock (see
 * {@link com.swa.workalloc.organization.OrganizationRepository#lockById}) before calling
 * a method here, since the queue is read and written together with task/employee rows.
 */
@Service
public class QueueService {

    private final WorkQueueRepository workQueue;

    public QueueService(WorkQueueRepository workQueue) {
        this.workQueue = workQueue;
    }

    /** New employee joins at the back of their organization's line. */
    @Transactional
    public void addToTail(Long employeeId, Long organizationId) {
        WorkQueue q = new WorkQueue();
        q.setEmployeeId(employeeId);
        q.setOrganizationId(organizationId);
        q.setPosition(workQueue.findMaxPosition(organizationId) + 1);
        workQueue.save(q);
    }

    /** Finished (or force-completed) their task: rejoin at the back, fair turn for everyone else. */
    @Transactional
    public void moveToTail(Long employeeId, Long organizationId) {
        workQueue.findByEmployeeId(employeeId).ifPresent(q -> {
            q.setPosition(workQueue.findMaxPosition(organizationId) + 1);
            workQueue.save(q);
        });
    }

    /** Deactivated: leaves the line entirely. Their history stays in the allocation table. */
    @Transactional
    public void removeFromQueue(Long employeeId) {
        workQueue.deleteByEmployeeId(employeeId);
    }

    public boolean isQueued(Long employeeId) {
        return workQueue.findByEmployeeId(employeeId).isPresent();
    }

    public List<WorkQueue> orderedQueue(Long organizationId) {
        return workQueue.findByOrganizationIdOrderByPositionAsc(organizationId);
    }
}
