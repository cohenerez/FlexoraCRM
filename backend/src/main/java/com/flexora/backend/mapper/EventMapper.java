package com.flexora.backend.mapper;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import com.flexora.backend.dto.EventDTO;
import com.flexora.backend.model.Event;

@Mapper(componentModel = "spring")
public interface EventMapper {

    @Mapping(target = "confirmedCount", ignore = true)
    @Mapping(target = "attendedCount", ignore = true)
    @Mapping(target = "seatsLeft", ignore = true)
    EventDTO toDto(Event event);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "invitesSentAt", ignore = true)
    Event toEntity(EventDTO dto);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "invitesSentAt", ignore = true)
    void updateEventFromDto(@MappingTarget Event entity, EventDTO dto);
}
