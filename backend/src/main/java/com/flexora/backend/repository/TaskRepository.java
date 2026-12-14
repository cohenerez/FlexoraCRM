package com.flexora.backend.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.flexora.backend.model.Task;
import com.flexora.backend.model.TaskStatus;


@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findByStatus(TaskStatus status);

    List<Task> findByParticipantId(Long participantId);

    List<Task> findByEventId(Long eventId);

    List<Task> findByPairingId(Long pairingId);

    long countByStatus(TaskStatus status);

    @Query("""
            select count(t) from Task t
             where t.status = :open
               and t.dueOn is not null
               and t.dueOn < :today
            """)
    long countOverdue(@Param("open") TaskStatus open, @Param("today") LocalDate today);
}
