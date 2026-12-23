package com.swa.workalloc.history;

public record DashboardResponse(
        long pending,
        long awaitingResponse,
        long inProgress,
        long completed,
        long peopleFree,
        long peopleOnLeave) {
}
