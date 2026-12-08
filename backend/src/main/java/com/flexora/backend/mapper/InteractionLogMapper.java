package com.flexora.backend.mapper;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import com.flexora.backend.dto.InteractionLogDTO;
import com.flexora.backend.model.InteractionLog;



@Mapper(componentModel = "spring")
public interface InteractionLogMapper {

    InteractionLogDTO toDto(InteractionLog interactionLog);

    InteractionLog toEntity(InteractionLogDTO interactionLogDTO);

    // Ignore values null for the customer.
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateInteractionLogFromDto(@MappingTarget InteractionLog entity, InteractionLogDTO dto);

}
