package com.swa.workalloc.auth;

import com.swa.workalloc.account.Role;

public record LoginResponse(String token, Role role, String name) {}
