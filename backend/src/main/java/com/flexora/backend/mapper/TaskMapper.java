package com.flexora.backend.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.flexora.backend.dto.TaskDTO;
import com.flexora.backend.model.Pairing;
import com.flexora.backend.model.Task;

@Mapper(componentModel = "spring")
public interface TaskMapper {

    @Mapping(target = "participantId", source = "participant.id")
    @Mapping(target = "participantName", source = "participant.fullName")
    @Mapping(target = "eventId", source = "event.id")
    @Mapping(target = "eventTitle", source = "event.title")
    @Mapping(target = "pairingId", source = "pairing.id")
    @Mapping(target = "pairingLabel", expression = "java(pairingLabel(task.getPairing()))")
    TaskDTO toDto(Task task);


    default String pairingLabel(Pairing pairing) {
        if (pairing == null) {
            return null;
        }
        String first = pairing.getParticipantA() == null ? "" : pairing.getParticipantA().getFullName();
        String second = pairing.getParticipantB() == null ? "" : pairing.getParticipantB().getFullName();
        if (first.isEmpty() && second.isEmpty()) {
            return null;
        }
        return first + " ו" + second;
    }
}
