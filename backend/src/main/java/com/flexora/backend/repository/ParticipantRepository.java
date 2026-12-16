package com.flexora.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import com.flexora.backend.model.Participant;
import com.flexora.backend.model.ParticipantStatus;

@Repository
public interface ParticipantRepository
        extends JpaRepository<Participant, Long>, JpaSpecificationExecutor<Participant> {

    Optional<Participant> findByPhone(String phone);

    boolean existsByPhone(String phone);

    Optional<Participant> findFirstByEmailIgnoreCase(String email);

    List<Participant> findByStatus(ParticipantStatus status);
}
