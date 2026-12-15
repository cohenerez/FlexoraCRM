package com.flexora.backend.repository;

import java.util.List;
import java.util.Optional;

import java.time.LocalDateTime;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.flexora.backend.model.IntakeStatus;
import com.flexora.backend.model.IntakeSubmission;
import com.flexora.backend.model.ParticipantSource;

@Repository
public interface IntakeSubmissionRepository extends JpaRepository<IntakeSubmission, Long> {

    Optional<IntakeSubmission> findBySourceAndExternalId(ParticipantSource source, String externalId);

    List<IntakeSubmission> findByStatusOrderByReceivedAtDesc(IntakeStatus status);

    List<IntakeSubmission> findTop200ByOrderByReceivedAtDesc();

    long countByStatus(IntakeStatus status);


    @Query(value = """
            SELECT * FROM intake_submissions
             WHERE status = 'PENDING_FETCH'
                OR (status = 'IN_FLIGHT' AND claimed_at < :cutoff)
             ORDER BY attempts, received_at
             LIMIT :batchSize
             FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<IntakeSubmission> claimBatch(@Param("cutoff") LocalDateTime cutoff,
                                      @Param("batchSize") int batchSize);

    @Query(value = """
            SELECT * FROM intake_submissions
             WHERE id = :id
               AND (status = 'PENDING_FETCH'
                 OR (status = 'IN_FLIGHT' AND claimed_at < :cutoff))
             FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    Optional<IntakeSubmission> claimOne(@Param("id") Long id,
                                        @Param("cutoff") LocalDateTime cutoff);
}
