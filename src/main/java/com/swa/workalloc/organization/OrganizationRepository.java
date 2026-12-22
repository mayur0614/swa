package com.swa.workalloc.organization;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface OrganizationRepository extends JpaRepository<Organization, Long> {

    boolean existsByCodeIgnoreCase(String code);

    /**
     * Locks the organization row for the rest of the current transaction.
     * The allocation engine takes this lock before it reads the queue or changes any task,
     * employee or allocation row for the organization, so two requests for the same
     * organization are serialized and can never pick the same free person for two tasks.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Organization o where o.id = :id")
    Optional<Organization> lockById(Long id);
}
