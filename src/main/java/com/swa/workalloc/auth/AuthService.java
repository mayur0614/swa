package com.swa.workalloc.auth;

import com.swa.workalloc.account.AccountStatus;
import com.swa.workalloc.account.LoginAccount;
import com.swa.workalloc.account.LoginAccountRepository;
import com.swa.workalloc.account.Role;
import com.swa.workalloc.common.ApiException;
import com.swa.workalloc.employee.EmployeeRepository;
import com.swa.workalloc.organization.Organization;
import com.swa.workalloc.organization.OrganizationRepository;
import com.swa.workalloc.security.CurrentUser;
import com.swa.workalloc.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final String BAD_LOGIN = "Invalid email or password.";

    private final LoginAccountRepository accounts;
    private final OrganizationRepository organizations;
    private final EmployeeRepository employees;
    private final com.swa.workalloc.faculty.FacultyRepository faculty;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(LoginAccountRepository accounts, OrganizationRepository organizations,
                       EmployeeRepository employees, com.swa.workalloc.faculty.FacultyRepository faculty,
                       PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.accounts = accounts;
        this.organizations = organizations;
        this.employees = employees;
        this.faculty = faculty;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        // One generic message for every failure, so nobody can probe which emails exist.
        LoginAccount account = accounts.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, BAD_LOGIN));

        if (!passwordEncoder.matches(request.password(), account.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, BAD_LOGIN);
        }
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, BAD_LOGIN);
        }
        // A super admin belongs to no organization, so an inactive organization cannot lock them out.
        if (account.getRole() != Role.SUPER_ADMIN) {
            Organization org = organizations.findById(account.getOrganizationId())
                    .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, BAD_LOGIN));
            if (!org.isActive()) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, BAD_LOGIN);
            }
        }

        return new LoginResponse(jwtService.generate(account), account.getRole(), displayName(account));
    }

    @Transactional(readOnly = true)
    public MeResponse me(CurrentUser user) {
        LoginAccount account = accounts.findById(user.userId())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Please log in again."));
        if (user.organizationId() == null) { // super admin
            return new MeResponse(account.getId(), account.getRole(), displayName(account), null, null);
        }
        Organization org = organizations.findById(user.organizationId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not found."));
        return new MeResponse(account.getId(), account.getRole(), displayName(account), org.getId(), org.getName());
    }

    private String displayName(LoginAccount account) {
        if (account.getRole() == Role.USER) {
            return employees.findByAccountId(account.getId())
                    .map(e -> e.getFullName())
                    .orElse(account.getEmail());
        }
        if (account.getRole() == Role.FACULTY) {
            return faculty.findByAccountId(account.getId()).map(f -> f.getFullName()).orElse(account.getEmail());
        }
        return account.getEmail(); // admins and super admins have no employee record
    }
}
