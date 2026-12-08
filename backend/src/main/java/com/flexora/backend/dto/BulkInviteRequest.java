package com.flexora.backend.dto;

import java.util.List;

import com.flexora.backend.model.InvitationChannel;

/**
 * What the "choose invitees" screen sends: a set of participants to add to one
 * event in a single call.
 */
public record BulkInviteRequest(List<Long> participantIds, InvitationChannel channel) {
}
