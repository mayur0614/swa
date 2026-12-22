package com.swa.workalloc.superadmin;

import com.swa.workalloc.account.AccountStatus;
import com.swa.workalloc.account.LoginAccount;
import com.swa.workalloc.account.LoginAccountRepository;
import com.swa.workalloc.account.Role;
import com.swa.workalloc.common.ApiException;
import com.swa.workalloc.organization.Organization;
import com.swa.workalloc.organization.OrganizationRepository;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * What a SUPER_ADMIN can do: manage the ADMIN logins of every organization.
 * Only accounts with role ADMIN are reachable here; an id that belongs to a USER or another
 * SUPER_ADMIN is answered with 404, as if it did not exist.
 */
@Service
public class SuperAdminService {

    private final LoginAccountRepository accounts;
    private final OrganizationRepository organizations;
    private final PasswordEncoder passwordEncoder;

    public SuperAdminService(LoginAccountRepository accounts, OrganizationRepository organizations,
                             PasswordEncoder passwordEncoder) {
        this.accounts = accounts;
        this.organizations = organizations;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<OrganizationSummary> listOrganizations() {
        return organizations.findAll().stream()
                .map(o -> new OrganizationSummary(o.getId(), o.getName(), o.getCode(), o.getAgeThreshold(), o.isActive()))
                .sorted((a, b) -> Long.compare(a.id(), b.id()))
                .toList();
    }

    @Transactional
    public OrganizationSummary createOrganization(CreateOrganizationRequest request) {
        String code = request.code().trim();
        if (organizations.existsByCodeIgnoreCase(code)) {
            throw new ApiException(HttpStatus.CONFLICT, "Organization code is already used.");
        }

        Organization org = new Organization();
        org.setName(request.name().trim());
        org.setCode(code);
        org.setAgeThreshold(request.ageThreshold() == null ? 40 : request.ageThreshold());
        org.setActive(true);
        organizations.save(org);

        return new OrganizationSummary(org.getId(), org.getName(), org.getCode(), org.getAgeThreshold(), org.isActive());
    }

    @Transactional
    public AdminAccountResponse create(CreateAdminRequest request) {
        Organization org = organizations.findById(request.organizationId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Organization not found."));

        String email = request.email().trim();
        if (accounts.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email is already used.");
        }

        LoginAccount admin = new LoginAccount();
        admin.setOrganizationId(org.getId());
        admin.setEmail(email);
        admin.setPasswordHash(passwordEncoder.encode(request.temporaryPassword()));
        admin.setRole(Role.ADMIN);
        admin.setStatus(AccountStatus.ACTIVE);
        accounts.save(admin);

        return toResponse(admin, org.getName());
    }

    /** Both filters are optional. */
    @Transactional(readOnly = true)
    public List<AdminAccountResponse> list(Long organizationId, AccountStatus status) {
        List<LoginAccount> found = organizationId == null
                ? accounts.findByRoleOrderById(Role.ADMIN)
                : accounts.findByRoleAndOrganizationIdOrderById(Role.ADMIN, organizationId);

        Map<Long, String> orgNames = organizations
                .findAllById(found.stream().map(LoginAccount::getOrganizationId).distinct().toList()).stream()
                .collect(Collectors.toMap(Organization::getId, Organization::getName));

        return found.stream()
                .filter(a -> status == null || a.getStatus() == status)
                .map(a -> toResponse(a, orgNames.get(a.getOrganizationId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminAccountResponse get(Long adminId) {
        return toResponse(findAdmin(adminId));
    }

    @Transactional
    public AdminAccountResponse updateEmail(Long adminId, UpdateAdminRequest request) {
        LoginAccount admin = findAdmin(adminId);
        String email = request.email().trim();

        boolean taken = accounts.findByEmailIgnoreCase(email)
                .filter(other -> !other.getId().equals(admin.getId()))
                .isPresent();
        if (taken) {
            throw new ApiException(HttpStatus.CONFLICT, "Email is already used.");
        }
        admin.setEmail(email);
        return toResponse(admin);
    }

    /**
     * Disable or re-enable an admin. An organization may never be left without an active admin,
     * otherwise nobody could manage its employees and tasks.
     */
    @Transactional
    public AdminAccountResponse setStatus(Long adminId, AccountStatus newStatus) {
        LoginAccount admin = findAdmin(adminId);

        if (newStatus == AccountStatus.DISABLED && admin.getStatus() == AccountStatus.ACTIVE) {
            // Same organization lock the allocation engine uses: two simultaneous disables serialize here.
            organizations.lockById(admin.getOrganizationId());
            long activeAdmins = accounts.countByOrganizationIdAndRoleAndStatus(
                    admin.getOrganizationId(), Role.ADMIN, AccountStatus.ACTIVE);
            if (activeAdmins <= 1) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "An organization must keep at least one active admin.");
            }
        }
        admin.setStatus(newStatus);
        return toResponse(admin);
    }

    @Transactional
    public void resetPassword(Long adminId, ResetPasswordRequest request) {
        LoginAccount admin = findAdmin(adminId);
        admin.setPasswordHash(passwordEncoder.encode(request.newPassword()));
    }

    // ---- helpers ----

    private LoginAccount findAdmin(Long adminId) {
        return accounts.findByIdAndRole(adminId, Role.ADMIN)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not found."));    }

    private AdminAccountResponse toResponse(LoginAccount admin) {
        String orgName = organizations.findById(admin.getOrganizationId()).map(Organization::getName).orElse(null);
        return toResponse(admin, orgName);
    }

    private AdminAccountResponse toResponse(LoginAccount admin, String organizationName) {
        return new AdminAccountResponse(admin.getId(), admin.getEmail(), admin.getOrganizationId(),
                organizationName, admin.getStatus());
    }
}
