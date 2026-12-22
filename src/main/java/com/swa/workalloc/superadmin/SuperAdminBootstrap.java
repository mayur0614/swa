package com.swa.workalloc.superadmin;

import com.swa.workalloc.account.AccountStatus;
import com.swa.workalloc.account.LoginAccount;
import com.swa.workalloc.account.LoginAccountRepository;
import com.swa.workalloc.account.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Creates the very first super admin at startup from SUPER_ADMIN_EMAIL and SUPER_ADMIN_PASSWORD.
 * Does nothing when a super admin already exists or when the settings are empty, so it is safe to
 * leave the settings in place. After the first start you may remove them: the account stays in the database.
 */
@Component
public class SuperAdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SuperAdminBootstrap.class);

    private final LoginAccountRepository accounts;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    public SuperAdminBootstrap(LoginAccountRepository accounts, PasswordEncoder passwordEncoder,
                               @Value("${app.bootstrap.super-admin-email:}") String email,
                               @Value("${app.bootstrap.super-admin-password:}") String password) {
        this.accounts = accounts;
        this.passwordEncoder = passwordEncoder;
        this.email = email == null ? "" : email.trim();
        this.password = password == null ? "" : password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isEmpty() && password.isEmpty()) {
            return;
        }
        if (email.isEmpty() || password.length() < 8) {
            log.warn("Super admin NOT created: SUPER_ADMIN_EMAIL is empty or SUPER_ADMIN_PASSWORD is shorter than 8 characters.");
            return;
        }
        if (accounts.existsByRole(Role.SUPER_ADMIN)) {
            return;
        }
        if (accounts.existsByEmailIgnoreCase(email)) {
            log.warn("Super admin NOT created: the email {} is already used by another account.", email);
            return;
        }

        LoginAccount superAdmin = new LoginAccount();
        superAdmin.setOrganizationId(null); // above all organizations
        superAdmin.setEmail(email);
        superAdmin.setPasswordHash(passwordEncoder.encode(password));
        superAdmin.setRole(Role.SUPER_ADMIN);
        superAdmin.setStatus(AccountStatus.ACTIVE);
        accounts.save(superAdmin);
        log.info("Super admin created for {}", email);
    }
}
