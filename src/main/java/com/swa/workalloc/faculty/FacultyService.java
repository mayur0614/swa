package com.swa.workalloc.faculty;

import com.swa.workalloc.account.AccountStatus;
import com.swa.workalloc.account.LoginAccount;
import com.swa.workalloc.account.LoginAccountRepository;
import com.swa.workalloc.account.Role;
import com.swa.workalloc.common.ApiException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FacultyService {

    private final FacultyRepository faculty;
    private final LoginAccountRepository accounts;
    private final PasswordEncoder passwordEncoder;

    public FacultyService(FacultyRepository faculty, LoginAccountRepository accounts,
                          PasswordEncoder passwordEncoder) {
        this.faculty = faculty;
        this.accounts = accounts;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public FacultyResponse create(Long organizationId, FacultyCreateRequest request) {
        String email = request.email().trim();
        if (accounts.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "email: already in use.");
        }
        LoginAccount account = new LoginAccount();
        account.setOrganizationId(organizationId);
        account.setEmail(email);
        account.setPasswordHash(passwordEncoder.encode(request.temporaryPassword()));
        account.setRole(Role.FACULTY);
        account.setStatus(AccountStatus.ACTIVE);
        account = accounts.save(account);

        Faculty member = new Faculty();
        member.setOrganizationId(organizationId);
        member.setAccountId(account.getId());
        member.setFullName(request.fullName().trim());
        return toResponse(faculty.save(member), account);
    }

    @Transactional(readOnly = true)
    public List<FacultyResponse> list(Long organizationId) {
        return faculty.findByOrganizationIdOrderByFullNameAsc(organizationId).stream()
                .map(f -> toResponse(f, account(f))).toList();
    }

    @Transactional
    public FacultyResponse update(Long organizationId, Long id, FacultyUpdateRequest request) {
        Faculty member = find(organizationId, id);
        LoginAccount account = account(member);
        String email = request.email().trim();
        if (accounts.findByEmailIgnoreCase(email).filter(a -> !a.getId().equals(account.getId())).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "email: already in use.");
        }
        member.setFullName(request.fullName().trim());
        account.setEmail(email);
        return toResponse(member, account);
    }

    @Transactional
    public void setStatus(Long organizationId, Long id, AccountStatus status) {
        account(find(organizationId, id)).setStatus(status);
    }

    @Transactional
    public void resetPassword(Long organizationId, Long id, String newPassword) {
        account(find(organizationId, id)).setPasswordHash(passwordEncoder.encode(newPassword));
    }

    public void requireActive(Long organizationId, Long id) {
        if (account(find(organizationId, id)).getStatus() != AccountStatus.ACTIVE) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "This faculty member is deactivated.");
        }
    }

    public Faculty findByAccount(Long accountId) {
        return faculty.findByAccountId(accountId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not found."));
    }

    private Faculty find(Long organizationId, Long id) {
        return faculty.findByIdAndOrganizationId(id, organizationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Faculty not found."));
    }

    private LoginAccount account(Faculty member) {
        return accounts.findById(member.getAccountId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not found."));
    }

    private FacultyResponse toResponse(Faculty f, LoginAccount a) {
        return new FacultyResponse(f.getId(), f.getFullName(), a.getEmail(), a.getStatus() == AccountStatus.ACTIVE);
    }
}
