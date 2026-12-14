package com.flexora.backend.service;

import java.util.List;

import com.flexora.backend.dto.PairingDTO;
import com.flexora.backend.dto.PairingRequest;
import com.flexora.backend.model.PairingStatus;

public interface PairingService {

    List<PairingDTO> findAll(PairingStatus status);

    PairingDTO get(Long id);

    List<PairingDTO> findByParticipant(Long participantId);

    List<PairingDTO> findByEvent(Long eventId);

    PairingDTO create(PairingRequest request);

    PairingDTO update(Long id, PairingRequest request);

    PairingDTO shareDetails(Long id);

    boolean delete(Long id);
}
