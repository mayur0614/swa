package com.swa.workalloc.superadmin;

import com.swa.workalloc.account.AccountStatus;
import jakarta.validation.constraints.NotNull;

public record AdminStatusRequest(@NotNull AccountStatus status) {}
