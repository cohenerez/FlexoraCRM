package com.flexora.backend.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.flexora.backend.dto.InvitationDTO;
import com.flexora.backend.model.Invitation;

@Mapper(componentModel = "spring")
public interface InvitationMapper {

    @Mapping(target = "participantId", source = "participant.id")
    @Mapping(target = "participantName", source = "participant.fullName")
    @Mapping(target = "participantPhone", source = "participant.phone")
    @Mapping(target = "participantMarketingConsent", source = "participant.marketingConsent")
    @Mapping(target = "participantAge", source = "participant.age")
    @Mapping(target = "participantGender", source = "participant.gender")
    @Mapping(target = "participantCity", source = "participant.city")
    @Mapping(target = "eventId", source = "event.id")
    @Mapping(target = "eventTitle", source = "event.title")
    @Mapping(target = "eventStartsAt", source = "event.startsAt")
    InvitationDTO toDto(Invitation invitation);
}
