package com.aryanmouli.graphqlapi.model;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/**
 * Task workflow. A task moves forward one step at a time and can be sent
 * back one step; DONE tasks can be reopened. Skipping steps (for example
 * TODO straight to DONE) is rejected so the board always reflects reality.
 */
public enum TaskStatus {
    TODO, IN_PROGRESS, IN_REVIEW, DONE;

    private static final Map<TaskStatus, Set<TaskStatus>> ALLOWED = new EnumMap<>(TaskStatus.class);

    static {
        ALLOWED.put(TODO, Set.of(IN_PROGRESS));
        ALLOWED.put(IN_PROGRESS, Set.of(IN_REVIEW, TODO));
        ALLOWED.put(IN_REVIEW, Set.of(DONE, IN_PROGRESS));
        ALLOWED.put(DONE, Set.of(IN_PROGRESS));
    }

    public boolean canTransitionTo(TaskStatus next) {
        return ALLOWED.getOrDefault(this, Set.of()).contains(next);
    }
}
