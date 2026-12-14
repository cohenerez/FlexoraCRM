package com.flexora.backend.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.flexora.backend.model.Pairing;
import com.flexora.backend.model.PairingStatus;


@Repository
public interface PairingRepository extends JpaRepository<Pairing, Long> {

    @Query("""
            select p from Pairing p
             where p.participantA.id = :participantId
                or p.participantB.id = :participantId
             order by p.createdAt desc
            """)
    List<Pairing> findByParticipant(@Param("participantId") Long participantId);

    List<Pairing> findBySourceEventIdOrderByCreatedAtDesc(Long sourceEventId);

    List<Pairing> findByStatusOrderByCreatedAtDesc(PairingStatus status);

    @Query("""
            select p from Pairing p
             where p.participantA.id = :lowId
               and p.participantB.id = :highId
               and p.status <> :closed
            """)
    Optional<Pairing> findOpenBetween(@Param("lowId") Long lowId,
                                      @Param("highId") Long highId,
                                      @Param("closed") PairingStatus closed);


    @Query("""
            select case when p.participantA.id = :participantId
                        then p.participantB.id else p.participantA.id end
              from Pairing p
             where (p.participantA.id = :participantId or p.participantB.id = :participantId)
               and (p.status in :metStatuses or p.metOn is not null)
            """)
    List<Long> findParticipantIdsAlreadyMet(@Param("participantId") Long participantId,
                                            @Param("metStatuses") Collection<PairingStatus> metStatuses);

    @Query("""
            select p.participantA.id, p.participantB.id
              from Pairing p
             where p.participantA.id in :participantIds
               and p.participantB.id in :participantIds
               and (p.status in :metStatuses or p.metOn is not null)
            """)
    List<Object[]> findMetPairsAmong(@Param("participantIds") Collection<Long> participantIds,
                                     @Param("metStatuses") Collection<PairingStatus> metStatuses);


    @Query("""
            select p.participantA.id, p.participantB.id
              from Pairing p
             where (p.status in :metStatuses or p.metOn is not null)
               and ( (p.participantA.id in :guestIds and p.participantB.id not in :guestIds)
                  or (p.participantB.id in :guestIds and p.participantA.id not in :guestIds) )
            """)
    List<Object[]> findMetPairsCrossing(@Param("guestIds") Collection<Long> guestIds,
                                        @Param("metStatuses") Collection<PairingStatus> metStatuses);


    @Query("""
            select count(p) from Pairing p
             where p.participantA.id = :lowId
               and p.participantB.id = :highId
               and (p.status in :metStatuses or p.metOn is not null)
            """)
    long countMetBetween(@Param("lowId") Long lowId,
                         @Param("highId") Long highId,
                         @Param("metStatuses") Collection<PairingStatus> metStatuses);
}
