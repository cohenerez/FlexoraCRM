package com.flexora.backend.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.flexora.backend.model.Event;
import com.flexora.backend.model.EventStatus;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {

    List<Event> findAllByOrderByStartsAtDesc();

    List<Event> findByStatusOrderByStartsAtAsc(EventStatus status);

    List<Event> findByStartsAtBetweenOrderByStartsAtAsc(LocalDateTime from, LocalDateTime to);


    @Query("""
            select e from Event e
             where e.invitesSendAt is not null
               and e.invitesSentAt is null
               and e.invitesSendAt <= :now
            """)
    List<Event> findDueForInvites(@Param("now") java.time.LocalDateTime now);
}
