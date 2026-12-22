package com.swa.workalloc.account;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoginAccountRepository extends JpaRepository<LoginAccount, Long> {
    Optional<LoginAccount> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByRole(Role role);

    Optional<LoginAccount> findByIdAndRole(Long id, Role role);

    List<LoginAccount> findByRoleOrderById(Role role);

    List<LoginAccount> findByRoleAndOrganizationIdOrderById(Role role, Long organizationId);

    long countByOrganizationIdAndRoleAndStatus(Long organizationId, Role role, AccountStatus status);
}
