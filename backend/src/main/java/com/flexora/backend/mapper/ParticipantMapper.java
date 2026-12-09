package com.flexora.backend.mapper;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import com.flexora.backend.dto.ParticipantDTO;
import com.flexora.backend.model.Participant;

@Mapper(componentModel = "spring")
public interface ParticipantMapper {

    @Mapping(target = "metGuests", ignore = true)
    ParticipantDTO toDto(Participant participant);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Participant toEntity(ParticipantDTO dto);

    /** Partial update: null fields in the DTO leave the entity untouched. */
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateParticipantFromDto(@MappingTarget Participant entity, ParticipantDTO dto);
}
