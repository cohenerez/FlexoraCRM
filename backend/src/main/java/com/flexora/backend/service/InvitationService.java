package com.flexora.backend.service;

import java.util.List;

import com.flexora.backend.dto.InvitationDTO;
import com.flexora.backend.dto.MetPairDTO;
import com.flexora.backend.model.InvitationChannel;
import com.flexora.backend.model.InvitationStatus;

public interface InvitationService {

    List<InvitationDTO> findByEvent(Long eventId);

    List<InvitationDTO> findByParticipant(Long participantId);

    InvitationDTO invite(Long eventId, Long participantId, InvitationChannel channel);

    List<InvitationDTO> inviteMany(Long eventId, List<Long> participantIds, InvitationChannel channel);

    InvitationDTO updateStatus(Long invitationId, InvitationStatus status);

    boolean delete(Long invitationId);

    List<MetPairDTO> findMetPairs(Long eventId);
}
