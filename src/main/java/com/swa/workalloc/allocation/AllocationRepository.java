package com.swa.workalloc.allocation;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface AllocationRepository extends JpaRepository<Allocation, Long>, JpaSpecificationExecutor<Allocation> {

    Optional<Allocation> findByTaskId(Long taskId);

    List<Allocation> findByTaskIdIn(List<Long> taskIds);

    List<Allocation> findByEmployeeIdAndCompletedAtIsNotNullOrderByCompletedAtDesc(Long employeeId);

    Optional<Allocation> findFirstByEmployeeIdAndCompletedAtIsNull(Long employeeId);
}
