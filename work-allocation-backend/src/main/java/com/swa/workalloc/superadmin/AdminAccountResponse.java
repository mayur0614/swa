package com.swa.workalloc.superadmin;

import com.swa.workalloc.account.AccountStatus;

public record AdminAccountResponse(Long id, String email, Long organizationId, String organizationName,
                                   AccountStatus status) {}
