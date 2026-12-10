package com.flexora.backend.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.flexora.backend.model.Invitation;
import com.flexora.backend.model.InvitationStatus;

@Repository
public interface InvitationRepository extends JpaRepository<Invitation, Long> {

    List<Invitation> findByEventIdOrderByInvitedAtAsc(Long eventId);

    List<Invitation> findByParticipantIdOrderByInvitedAtDesc(Long participantId);

    boolean existsByParticipantIdAndEventId(Long participantId, Long eventId);

    long countByEventIdAndStatus(Long eventId, InvitationStatus status);


    @Query("""
            select distinct other.participant.id
              from Invitation mine, Invitation other
             where other.event.id = mine.event.id
               and mine.participant.id = :participantId
               and other.participant.id <> :participantId
               and mine.status = :attended
               and other.status = :attended
            """)
    List<Long> findParticipantIdsAlreadyMet(@Param("participantId") Long participantId,
                                            @Param("attended") InvitationStatus attended);


    @Query("""
            select a.participant.id, b.participant.id, count(distinct a.event.id)
              from Invitation a, Invitation b
             where a.event.id = b.event.id
               and a.event.id <> :excludeEventId
               and a.status = :attended
               and b.status = :attended
               and a.participant.id < b.participant.id
               and a.participant.id in :participantIds
               and b.participant.id in :participantIds
             group by a.participant.id, b.participant.id
            """)
    List<Object[]> findMetPairsAmong(@Param("excludeEventId") Long excludeEventId,
                                     @Param("participantIds") Collection<Long> participantIds,
                                     @Param("attended") InvitationStatus attended);

    /**
     * For everyone outside the guest list, how many people ON the guest list they
     * have already attended an event with.
     *
     * Rows of {candidateParticipantId, guestsAlreadyMet}. Candidates with no
     * overlap simply do not appear.
     */
    @Query("""
            select candidate.participant.id, count(distinct guest.participant.id)
              from Invitation guest, Invitation candidate
             where guest.event.id = candidate.event.id
               and guest.event.id <> :excludeEventId
               and guest.status = :attended
               and candidate.status = :attended
               and guest.participant.id in :guestIds
               and candidate.participant.id not in :guestIds
             group by candidate.participant.id
            """)
    List<Object[]> countGuestsAlreadyMet(@Param("excludeEventId") Long excludeEventId,
                                         @Param("guestIds") Collection<Long> guestIds,
                                         @Param("attended") InvitationStatus attended);

    /**
     * The same overlap as countGuestsAlreadyMet, but as {candidateId, guestId}
     * rows instead of a count.
     *
     * Counting is done in the service now that a meeting can also come from a
     * pairing: two people who both attended an evening AND were matched
     * privately have still met once, and adding two counts together would say
     * twice. Set union says once.
     */
    @Query("""
            select distinct candidate.participant.id, guest.participant.id
              from Invitation guest, Invitation candidate
             where guest.event.id = candidate.event.id
               and guest.event.id <> :excludeEventId
               and guest.status = :attended
               and candidate.status = :attended
               and guest.participant.id in :guestIds
               and candidate.participant.id not in :guestIds
            """)
    List<Object[]> findGuestsAlreadyMetPairs(@Param("excludeEventId") Long excludeEventId,
                                             @Param("guestIds") Collection<Long> guestIds,
                                             @Param("attended") InvitationStatus attended);


    /** How many events these two have both attended. Zero means they have not met. */
    @Query("""
            select count(distinct a.event.id)
              from Invitation a, Invitation b
             where a.event.id = b.event.id
               and a.participant.id = :firstId
               and b.participant.id = :secondId
               and a.status = :attended
               and b.status = :attended
            """)
    long countSharedAttendedEvents(@Param("firstId") Long firstId,
                                   @Param("secondId") Long secondId,
                                   @Param("attended") InvitationStatus attended);
}
