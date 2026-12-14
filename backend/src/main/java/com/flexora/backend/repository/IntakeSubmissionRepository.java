package com.flexora.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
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
}
