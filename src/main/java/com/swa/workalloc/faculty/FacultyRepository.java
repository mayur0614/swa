package com.swa.workalloc.faculty;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FacultyRepository extends JpaRepository<Faculty, Long> {
    Optional<Faculty> findByIdAndOrganizationId(Long id, Long organizationId);
    Optional<Faculty> findByAccountId(Long accountId);
    List<Faculty> findByOrganizationIdOrderByFullNameAsc(Long organizationId);
}
