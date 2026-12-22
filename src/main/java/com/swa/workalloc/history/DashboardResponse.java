package com.swa.workalloc.history;

public record DashboardResponse(
        long pending,
        long inProgress,
        long completed,
        long peopleFree,
        long peopleOnLeave) {
}
