package com.swa.workalloc.employee;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    Optional<Employee> findByAccountId(Long accountId);

    Optional<Employee> findByAccountIdAndOrganizationId(Long accountId, Long organizationId);

    Optional<Employee> findByIdAndOrganizationId(Long id, Long organizationId);

    List<Employee> findByOrganizationIdOrderByFullNameAsc(Long organizationId);
}
