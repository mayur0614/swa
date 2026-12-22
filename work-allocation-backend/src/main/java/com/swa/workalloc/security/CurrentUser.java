package com.swa.workalloc.security;

import com.swa.workalloc.account.Role;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** The logged-in person, read from the token. organizationId always comes from here. */
public record CurrentUser(Long userId, Role role, Long organizationId) {

    public static CurrentUser get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CurrentUser user)) {
            throw new IllegalStateException("No authenticated user");
        }
        return user;
    }
}
