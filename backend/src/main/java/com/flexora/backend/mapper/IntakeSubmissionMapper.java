package com.flexora.backend.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.flexora.backend.dto.IntakeSubmissionDTO;
import com.flexora.backend.model.IntakeSubmission;

@Mapper(componentModel = "spring")
public interface IntakeSubmissionMapper {

    @Mapping(target = "matchedParticipantId", ignore = true)
    @Mapping(target = "matchedParticipantName", ignore = true)
    @Mapping(target = "matchedParticipantPhone", ignore = true)
    @Mapping(target = "matchedParticipantEmail", ignore = true)
    @Mapping(target = "matchedParticipantCity", ignore = true)
    IntakeSubmissionDTO toDto(IntakeSubmission submission);
}
