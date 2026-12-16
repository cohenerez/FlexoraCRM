package com.flexora.backend.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TaskTest {

    private static Task task(TaskStatus status, LocalDate dueOn) {
        Task t = new Task();
        t.setStatus(status);
        t.setDueOn(dueOn);
        return t;
    }

    @Test
    @DisplayName("an open task past its date is overdue")
    void overdueWhenPast() {
        assertThat(task(TaskStatus.OPEN, LocalDate.now().minusDays(1)).isOverdue()).isTrue();
    }

    @Test
    @DisplayName("today is not late")
    void todayIsNotOverdue() {
        assertThat(task(TaskStatus.OPEN, LocalDate.now()).isOverdue()).isFalse();
    }

    @Test
    @DisplayName("a task still to come is not overdue")
    void futureIsNotOverdue() {
        assertThat(task(TaskStatus.OPEN, LocalDate.now().plusDays(1)).isOverdue()).isFalse();
    }

    @Test
    @DisplayName("a task with no date is never overdue")
    void noDateNeverOverdue() {
        assertThat(task(TaskStatus.OPEN, null).isOverdue()).isFalse();
    }

    @Test
    @DisplayName("a finished task is not overdue, however late it was")
    void doneIsNeverOverdue() {
        assertThat(task(TaskStatus.DONE, LocalDate.now().minusMonths(3)).isOverdue()).isFalse();
    }

    @Test
    @DisplayName("a new task is open and of normal priority")
    void defaults() {
        Task t = new Task();
        assertThat(t.getStatus()).isEqualTo(TaskStatus.OPEN);
        assertThat(t.getPriority()).isEqualTo(TaskPriority.NORMAL);
        assertThat(t.isOverdue()).isFalse();
    }
}
