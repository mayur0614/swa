package com.swa.workalloc.auth;

import com.swa.workalloc.account.Role;

public record MeResponse(Long userId, Role role, String name, Long organizationId, String organizationName) {}
