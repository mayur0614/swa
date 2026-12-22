package com.swa.workalloc.common;

import java.time.Instant;

/** The one JSON error shape used everywhere: time, status, message, path. */
public record ApiError(Instant time, int status, String message, String path) {}
