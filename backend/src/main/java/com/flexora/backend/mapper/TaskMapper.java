package com.flexora.backend.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.flexora.backend.dto.TaskDTO;
import com.flexora.backend.model.Task;

@Mapper(componentModel = "spring")
public interface TaskMapper {

    @Mapping(target = "participantId", source = "participant.id")
    @Mapping(target = "participantName", source = "participant.fullName")
    @Mapping(target = "eventId", source = "event.id")
    @Mapping(target = "eventTitle", source = "event.title")
    @Mapping(target = "assigneeId", source = "assignee.id")
    @Mapping(target = "assigneeName", source = "assignee.username")
    TaskDTO toDto(Task task);
}
