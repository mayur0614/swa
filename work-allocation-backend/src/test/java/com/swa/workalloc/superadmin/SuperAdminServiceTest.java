package com.swa.workalloc.superadmin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.swa.workalloc.account.AccountStatus;
import com.swa.workalloc.account.LoginAccount;
import com.swa.workalloc.account.LoginAccountRepository;
import com.swa.workalloc.account.Role;
import com.swa.workalloc.common.ApiException;
import com.swa.workalloc.organization.Organization;
import com.swa.workalloc.organization.OrganizationRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class SuperAdminServiceTest {

    @Mock LoginAccountRepository accounts;
    @Mock OrganizationRepository organizations;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private SuperAdminService service;

    @BeforeEach
    void setUp() {
        service = new SuperAdminService(accounts, organizations, encoder);
    }

    private Organization org(long id) {
        Organization o = new Organization();
        o.setId(id);
        o.setName("Org " + id);
        o.setActive(true);
        return o;
    }

    private LoginAccount admin(long id, long orgId, AccountStatus status) {
        LoginAccount a = new LoginAccount();
        a.setId(id);
        a.setOrganizationId(orgId);
        a.setEmail("admin" + id + "@x.com");
        a.setRole(Role.ADMIN);
        a.setStatus(status);
        a.setPasswordHash("old");
        return a;
    }

    @Test
    void createMakesAnActiveAdminOfThatOrganization() {
        when(organizations.findById(1L)).thenReturn(Optional.of(org(1)));
        when(accounts.existsByEmailIgnoreCase("new@x.com")).thenReturn(false);
        when(accounts.save(any(LoginAccount.class))).thenAnswer(inv -> {
            LoginAccount saved = inv.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        AdminAccountResponse response = service.create(new CreateAdminRequest(1L, " new@x.com ", "Temp@12345"));

        assertEquals(10L, response.id());
        assertEquals("new@x.com", response.email());
        assertEquals(1L, response.organizationId());
        assertEquals(AccountStatus.ACTIVE, response.status());
    }

    @Test
    void createWithUsedEmailGives409() {
        when(organizations.findById(1L)).thenReturn(Optional.of(org(1)));
        when(accounts.existsByEmailIgnoreCase("a@demo.com")).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class,
                () -> service.create(new CreateAdminRequest(1L, "a@demo.com", "Temp@12345")));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(accounts, never()).save(any(LoginAccount.class));
    }

    @Test
    void createForUnknownOrganizationGives404() {
        when(organizations.findById(99L)).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class,
                () -> service.create(new CreateAdminRequest(99L, "x@x.com", "Temp@12345")));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    void anIdThatIsNotAnAdminIsNotFound() {
        when(accounts.findByIdAndRole(5L, Role.ADMIN)).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () -> service.get(5L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    void lastActiveAdminOfAnOrganizationCannotBeDisabled() {
        LoginAccount only = admin(7L, 1L, AccountStatus.ACTIVE);
        when(accounts.findByIdAndRole(7L, Role.ADMIN)).thenReturn(Optional.of(only));
        when(accounts.countByOrganizationIdAndRoleAndStatus(1L, Role.ADMIN, AccountStatus.ACTIVE)).thenReturn(1L);

        ApiException ex = assertThrows(ApiException.class, () -> service.setStatus(7L, AccountStatus.DISABLED));
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, ex.getStatus());
        assertEquals(AccountStatus.ACTIVE, only.getStatus());
    }

    @Test
    void anAdminCanBeDisabledWhenAnotherActiveAdminRemains() {
        LoginAccount first = admin(7L, 1L, AccountStatus.ACTIVE);
        when(accounts.findByIdAndRole(7L, Role.ADMIN)).thenReturn(Optional.of(first));
        when(accounts.countByOrganizationIdAndRoleAndStatus(1L, Role.ADMIN, AccountStatus.ACTIVE)).thenReturn(2L);
        when(organizations.findById(1L)).thenReturn(Optional.of(org(1)));

        AdminAccountResponse response = service.setStatus(7L, AccountStatus.DISABLED);

        assertEquals(AccountStatus.DISABLED, response.status());
    }

    @Test
    void resetPasswordStoresANewBCryptHash() {
        LoginAccount target = admin(7L, 1L, AccountStatus.ACTIVE);
        when(accounts.findByIdAndRole(7L, Role.ADMIN)).thenReturn(Optional.of(target));

        service.resetPassword(7L, new ResetPasswordRequest("BrandNew@123"));

        assertEquals(true, encoder.matches("BrandNew@123", target.getPasswordHash()));
    }
}
