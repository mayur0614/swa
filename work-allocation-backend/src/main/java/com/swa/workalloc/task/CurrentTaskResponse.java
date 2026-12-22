package com.swa.workalloc.task;

/** Wraps the user's current task so "no task right now" is a normal 200 with task: null. */
public record CurrentTaskResponse(TaskResponse task) {
}
