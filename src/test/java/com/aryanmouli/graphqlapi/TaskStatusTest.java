package com.aryanmouli.graphqlapi;

import com.aryanmouli.graphqlapi.model.TaskStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TaskStatusTest {

    @Test
    void forwardPathIsAllowedStepByStep() {
        assertThat(TaskStatus.TODO.canTransitionTo(TaskStatus.IN_PROGRESS)).isTrue();
        assertThat(TaskStatus.IN_PROGRESS.canTransitionTo(TaskStatus.IN_REVIEW)).isTrue();
        assertThat(TaskStatus.IN_REVIEW.canTransitionTo(TaskStatus.DONE)).isTrue();
    }

    @Test
    void skippingAndSameStatusAreNotAllowed() {
        assertThat(TaskStatus.TODO.canTransitionTo(TaskStatus.DONE)).isFalse();
        assertThat(TaskStatus.TODO.canTransitionTo(TaskStatus.TODO)).isFalse();
        assertThat(TaskStatus.DONE.canTransitionTo(TaskStatus.TODO)).isFalse();
    }

    @Test
    void sendingBackAndReopeningAreAllowed() {
        assertThat(TaskStatus.IN_PROGRESS.canTransitionTo(TaskStatus.TODO)).isTrue();
        assertThat(TaskStatus.IN_REVIEW.canTransitionTo(TaskStatus.IN_PROGRESS)).isTrue();
        assertThat(TaskStatus.DONE.canTransitionTo(TaskStatus.IN_PROGRESS)).isTrue();
    }
}
