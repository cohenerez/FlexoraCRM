package com.flexora.backend.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.flexora.backend.dto.PairingDTO;
import com.flexora.backend.model.Pairing;

@Mapper(componentModel = "spring")
public interface PairingMapper {

    @Mapping(target = "participantAId", source = "participantA.id")
    @Mapping(target = "participantAName", source = "participantA.fullName")
    @Mapping(target = "participantAPhone", source = "participantA.phone")
    @Mapping(target = "participantAAge", source = "participantA.age")
    @Mapping(target = "participantAGender", source = "participantA.gender")
    @Mapping(target = "participantACity", source = "participantA.city")
    @Mapping(target = "participantBId", source = "participantB.id")
    @Mapping(target = "participantBName", source = "participantB.fullName")
    @Mapping(target = "participantBPhone", source = "participantB.phone")
    @Mapping(target = "participantBAge", source = "participantB.age")
    @Mapping(target = "participantBGender", source = "participantB.gender")
    @Mapping(target = "participantBCity", source = "participantB.city")
    @Mapping(target = "sourceEventId", source = "sourceEvent.id")
    @Mapping(target = "sourceEventTitle", source = "sourceEvent.title")
    @Mapping(target = "sourceEventStartsAt", source = "sourceEvent.startsAt")
    PairingDTO toDto(Pairing pairing);
}
