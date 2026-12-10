package com.flexora.backend.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import com.flexora.backend.model.Task;
import com.flexora.backend.model.TaskStatus;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long>, JpaSpecificationExecutor<Task> {

    List<Task> findByParticipantIdOrderByDueAtAsc(Long participantId);

    List<Task> findByEventIdOrderByDueAtAsc(Long eventId);

    /** Open tasks whose deadline has passed. */
    List<Task> findByStatusAndDueAtBeforeOrderByDueAtAsc(TaskStatus status, LocalDateTime before);

    long countByStatus(TaskStatus status);
}
