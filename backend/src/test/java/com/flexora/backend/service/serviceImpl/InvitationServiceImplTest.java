
package com.flexora.backend.service.serviceImpl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.web.server.ResponseStatusException;

import com.flexora.backend.dto.InvitationDTO;
import com.flexora.backend.dto.MetPairDTO;
import com.flexora.backend.mapper.InvitationMapper;
import com.flexora.backend.model.Event;
import com.flexora.backend.model.Invitation;
import com.flexora.backend.model.InvitationChannel;
import com.flexora.backend.model.InvitationStatus;
import com.flexora.backend.model.Participant;
import com.flexora.backend.repository.EventRepository;
import com.flexora.backend.repository.InvitationRepository;
import com.flexora.backend.repository.PairingRepository;
import com.flexora.backend.repository.ParticipantRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InvitationServiceImplTest {

    @Mock private InvitationRepository invitationRepository;
    @Mock private EventRepository eventRepository;
    @Mock private ParticipantRepository participantRepository;
    @Mock private PairingRepository pairingRepository;
    @Mock private InvitationMapper invitationMapper;

    @InjectMocks private InvitationServiceImpl service;

    @BeforeEach
    void stubMapper() {
        when(invitationMapper.toDto(any(Invitation.class))).thenAnswer(call -> {
            Invitation source = call.getArgument(0);
            InvitationDTO dto = new InvitationDTO();
            dto.setId(source.getId());
            dto.setStatus(source.getStatus());
            dto.setChannel(source.getChannel());
            if (source.getParticipant() != null) {
                dto.setParticipantId(source.getParticipant().getId());
                dto.setParticipantName(source.getParticipant().getFullName());
            }
            if (source.getEvent() != null) {
                dto.setEventId(source.getEvent().getId());
            }
            return dto;
        });
    }

    private static Event evening(Long id, Integer capacity) {
        Event event = new Event();
        event.setId(id);
        event.setTitle("ערב היכרות");
        event.setStartsAt(LocalDateTime.now().plusWeeks(1));
        event.setCapacity(capacity);
        return event;
    }

    private static Participant person(Long id, String firstName) {
        Participant p = new Participant();
        p.setId(id);
        p.setFirstName(firstName);
        return p;
    }

    private static Invitation invitation(Long id, Event event, Participant participant, InvitationStatus status) {
        Invitation invitation = new Invitation();
        invitation.setId(id);
        invitation.setEvent(event);
        invitation.setParticipant(participant);
        invitation.setStatus(status);
        return invitation;
    }

    @Nested
    @DisplayName("inviting one person")
    class InvitingOne {

        @Test
        @DisplayName("puts them on the list as invited")
        void createsAsInvited() {
            Event event = evening(10L, 40);
            Participant person = person(1L, "נועה");
            when(eventRepository.findById(10L)).thenReturn(Optional.of(event));
            when(invitationRepository.existsByParticipantIdAndEventId(1L, 10L)).thenReturn(false);
            when(participantRepository.findById(1L)).thenReturn(Optional.of(person));
            when(invitationRepository.save(any(Invitation.class))).thenAnswer(c -> c.getArgument(0));

            InvitationDTO dto = service.invite(10L, 1L, InvitationChannel.WHATSAPP);

            assertThat(dto.getStatus()).isEqualTo(InvitationStatus.INVITED);
            assertThat(dto.getChannel()).isEqualTo(InvitationChannel.WHATSAPP);
            assertThat(dto.getParticipantId()).isEqualTo(1L);
            assertThat(dto.getEventId()).isEqualTo(10L);
        }

        @Test
        @DisplayName("refuses an evening that does not exist")
        void refusesMissingEvent() {
            when(eventRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.invite(99L, 1L, InvitationChannel.PHONE))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("Event not found");
        }

        @Test
        @DisplayName("refuses someone who is already on the list")
        void refusesDuplicate() {
            when(eventRepository.findById(10L)).thenReturn(Optional.of(evening(10L, 40)));
            when(invitationRepository.existsByParticipantIdAndEventId(1L, 10L)).thenReturn(true);

            assertThatThrownBy(() -> service.invite(10L, 1L, InvitationChannel.PHONE))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("already on the list");

            verify(invitationRepository, never()).save(any());
        }

        @Test
        @DisplayName("refuses a participant that does not exist")
        void refusesMissingParticipant() {
            when(eventRepository.findById(10L)).thenReturn(Optional.of(evening(10L, 40)));
            when(invitationRepository.existsByParticipantIdAndEventId(99L, 10L)).thenReturn(false);
            when(participantRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.invite(10L, 99L, InvitationChannel.PHONE))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("Participant not found");
        }
    }

    @Nested
    @DisplayName("inviting several people at once")
    class InvitingMany {

        @Test
        @DisplayName("an empty list invites nobody and asks the database nothing")
        void emptyList() {
            assertThat(service.inviteMany(10L, List.of(), InvitationChannel.WHATSAPP)).isEmpty();
            assertThat(service.inviteMany(10L, null, InvitationChannel.WHATSAPP)).isEmpty();

            verify(eventRepository, never()).findById(anyLong());
        }

        @Test
        @DisplayName("skips those already on the list and invites the rest")
        void skipsThoseAlreadyInvited() {
            Event event = evening(10L, 40);
            when(eventRepository.findById(10L)).thenReturn(Optional.of(event));
            when(invitationRepository.existsByParticipantIdAndEventId(1L, 10L)).thenReturn(true);
            when(invitationRepository.existsByParticipantIdAndEventId(2L, 10L)).thenReturn(false);
            when(participantRepository.findById(2L)).thenReturn(Optional.of(person(2L, "דנה")));
            when(invitationRepository.save(any(Invitation.class))).thenAnswer(c -> c.getArgument(0));

            List<InvitationDTO> created = service.inviteMany(10L, List.of(1L, 2L), InvitationChannel.WHATSAPP);

            assertThat(created).extracting(InvitationDTO::getParticipantId).containsExactly(2L);
        }

        @Test
        @DisplayName("the same person listed twice is invited once")
        void deduplicatesTheRequest() {
            Event event = evening(10L, 40);
            when(eventRepository.findById(10L)).thenReturn(Optional.of(event));
            when(invitationRepository.existsByParticipantIdAndEventId(anyLong(), anyLong())).thenReturn(false);
            when(participantRepository.findById(1L)).thenReturn(Optional.of(person(1L, "נועה")));
            when(invitationRepository.save(any(Invitation.class))).thenAnswer(c -> c.getArgument(0));

            assertThat(service.inviteMany(10L, List.of(1L, 1L, 1L), InvitationChannel.WHATSAPP)).hasSize(1);
            verify(invitationRepository).save(any(Invitation.class));
        }

        @Test
        @DisplayName("a missing evening stops the whole batch")
        void missingEventStopsEverything() {
            when(eventRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.inviteMany(99L, List.of(1L, 2L), InvitationChannel.PHONE))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("Event not found");

            verify(invitationRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("answering an invitation")
    class UpdatingStatus {

        @Test
        @DisplayName("records the answer and when it came")
        void stampsRespondedAt() {
            Invitation invitation = invitation(5L, evening(10L, 40), person(1L, "נועה"), InvitationStatus.INVITED);
            when(invitationRepository.findById(5L)).thenReturn(Optional.of(invitation));
            when(invitationRepository.countByEventIdAndStatus(10L, InvitationStatus.CONFIRMED)).thenReturn(3L);
            when(invitationRepository.save(any(Invitation.class))).thenAnswer(c -> c.getArgument(0));

            service.updateStatus(5L, InvitationStatus.CONFIRMED);

            assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.CONFIRMED);
            assertThat(invitation.getRespondedAt()).isNotNull();
        }

        @Test
        @DisplayName("moving back to invited is not an answer")
        void invitedIsNotAnAnswer() {
            Invitation invitation = invitation(5L, evening(10L, 40), person(1L, "נועה"), InvitationStatus.DECLINED);
            when(invitationRepository.findById(5L)).thenReturn(Optional.of(invitation));
            when(invitationRepository.save(any(Invitation.class))).thenAnswer(c -> c.getArgument(0));

            service.updateStatus(5L, InvitationStatus.INVITED);

            assertThat(invitation.getRespondedAt()).isNull();
        }

        @Test
        @DisplayName("refuses to confirm someone into a full evening")
        void refusesWhenFull() {
            Invitation invitation = invitation(5L, evening(10L, 20), person(1L, "נועה"), InvitationStatus.INVITED);
            when(invitationRepository.findById(5L)).thenReturn(Optional.of(invitation));
            when(invitationRepository.countByEventIdAndStatus(10L, InvitationStatus.CONFIRMED)).thenReturn(20L);

            assertThatThrownBy(() -> service.updateStatus(5L, InvitationStatus.CONFIRMED))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("full");

            verify(invitationRepository, never()).save(any());
        }

        @Test
        @DisplayName("an evening with no capacity set never fills up")
        void noCapacityNeverFull() {
            Invitation invitation = invitation(5L, evening(10L, null), person(1L, "נועה"), InvitationStatus.INVITED);
            when(invitationRepository.findById(5L)).thenReturn(Optional.of(invitation));
            when(invitationRepository.save(any(Invitation.class))).thenAnswer(c -> c.getArgument(0));

            service.updateStatus(5L, InvitationStatus.CONFIRMED);

            assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.CONFIRMED);
            verify(invitationRepository, never()).countByEventIdAndStatus(anyLong(), any());
        }

        @Test
        @DisplayName("confirming someone who is already confirmed does not take another seat")
        void reconfirmingDoesNotCountAgain() {
            Invitation invitation = invitation(5L, evening(10L, 20), person(1L, "נועה"), InvitationStatus.CONFIRMED);
            when(invitationRepository.findById(5L)).thenReturn(Optional.of(invitation));
            when(invitationRepository.save(any(Invitation.class))).thenAnswer(c -> c.getArgument(0));

            service.updateStatus(5L, InvitationStatus.CONFIRMED);

            verify(invitationRepository, never()).countByEventIdAndStatus(anyLong(), any());
        }

        @Test
        @DisplayName("moving someone to the waiting list is never blocked by capacity")
        void waitlistIsAlwaysAllowed() {
            Invitation invitation = invitation(5L, evening(10L, 1), person(1L, "נועה"), InvitationStatus.INVITED);
            when(invitationRepository.findById(5L)).thenReturn(Optional.of(invitation));
            when(invitationRepository.save(any(Invitation.class))).thenAnswer(c -> c.getArgument(0));

            service.updateStatus(5L, InvitationStatus.WAITLIST);

            assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.WAITLIST);
            verify(invitationRepository, never()).countByEventIdAndStatus(anyLong(), any());
        }

        @Test
        @DisplayName("refuses an invitation that does not exist")
        void refusesMissingInvitation() {
            when(invitationRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.updateStatus(99L, InvitationStatus.ATTENDED))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("Invitation not found");
        }
    }

    @Nested
    @DisplayName("warning who on the list already knows whom")
    class MetPairs {

        @Test
        @DisplayName("one guest cannot have met anybody on the list")
        void fewerThanTwoGuests() {
            when(invitationRepository.findByEventIdOrderByInvitedAtAsc(10L))
                    .thenReturn(List.of(invitation(1L, evening(10L, 40), person(1L, "נועה"), InvitationStatus.INVITED)));

            assertThat(service.findMetPairs(10L)).isEmpty();
            verify(invitationRepository, never()).findMetPairsAmong(any(), any(), any());
        }

        @Test
        @DisplayName("reports evenings shared and says when a pairing is the reason")
        void combinesBothSources() {
            Event event = evening(10L, 40);
            Participant noa = person(1L, "נועה");
            noa.setLastName("לוי");
            Participant dana = person(2L, "דנה");
            Participant ruth = person(3L, "רות");
            when(invitationRepository.findByEventIdOrderByInvitedAtAsc(10L)).thenReturn(List.of(
                    invitation(1L, event, noa, InvitationStatus.INVITED),
                    invitation(2L, event, dana, InvitationStatus.INVITED),
                    invitation(3L, event, ruth, InvitationStatus.INVITED)));

            // The type witness is load-bearing: the query returns List<Object[]>,
            // and a bare List.of(new Object[]{...}) with a single argument is read
            // as the varargs array itself, which infers List<Object>.
            when(invitationRepository.findMetPairsAmong(eq(10L), any(), eq(InvitationStatus.ATTENDED)))
                    .thenReturn(List.<Object[]>of(new Object[]{1L, 2L, 2L}));
            when(pairingRepository.findMetPairsAmong(any(), any()))
                    .thenReturn(List.<Object[]>of(new Object[]{1L, 3L}));

            List<MetPairDTO> pairs = service.findMetPairs(10L);

            assertThat(pairs).hasSize(2);
            assertThat(pairs.get(0).firstParticipantName()).isEqualTo("נועה לוי");
            assertThat(pairs.get(0).sharedEvents()).isEqualTo(2L);
            assertThat(pairs.get(0).viaPairing()).isFalse();
            assertThat(pairs.get(1).secondParticipantId()).isEqualTo(3L);
            assertThat(pairs.get(1).sharedEvents()).isZero();
            assertThat(pairs.get(1).viaPairing()).isTrue();
        }

        @Test
        @DisplayName("a pair who both attended together and were paired keeps its event count")
        void pairingKeepsTheSharedEventCount() {
            Event event = evening(10L, 40);
            when(invitationRepository.findByEventIdOrderByInvitedAtAsc(10L)).thenReturn(List.of(
                    invitation(1L, event, person(1L, "נועה"), InvitationStatus.INVITED),
                    invitation(2L, event, person(2L, "דנה"), InvitationStatus.INVITED)));
            when(invitationRepository.findMetPairsAmong(any(), any(), any()))
                    .thenReturn(List.<Object[]>of(new Object[]{1L, 2L, 3L}));
            when(pairingRepository.findMetPairsAmong(any(), any()))
                    .thenReturn(List.<Object[]>of(new Object[]{1L, 2L}));

            assertThat(service.findMetPairs(10L))
                    .singleElement()
                    .satisfies(pair -> {
                        assertThat(pair.sharedEvents()).isEqualTo(3L);
                        assertThat(pair.viaPairing()).isTrue();
                    });
        }

        @Test
        @DisplayName("the current evening is left out of the count")
        void excludesTheEveningBeingPlanned() {
            Event event = evening(10L, 40);
            when(invitationRepository.findByEventIdOrderByInvitedAtAsc(10L)).thenReturn(List.of(
                    invitation(1L, event, person(1L, "נועה"), InvitationStatus.INVITED),
                    invitation(2L, event, person(2L, "דנה"), InvitationStatus.INVITED)));
            when(invitationRepository.findMetPairsAmong(any(), any(), any())).thenReturn(List.of());
            when(pairingRepository.findMetPairsAmong(any(), any())).thenReturn(List.of());

            service.findMetPairs(10L);

            ArgumentCaptor<Long> excluded = ArgumentCaptor.forClass(Long.class);
            verify(invitationRepository).findMetPairsAmong(excluded.capture(), any(), eq(InvitationStatus.ATTENDED));
            assertThat(excluded.getValue()).isEqualTo(10L);
        }
    }

    @Nested
    @DisplayName("removing someone from a list")
    class Deleting {

        @Test
        void deletesExisting() {
            when(invitationRepository.existsById(5L)).thenReturn(true);

            assertThat(service.delete(5L)).isTrue();
            verify(invitationRepository).deleteById(5L);
        }

        @Test
        void missingIsFalse() {
            when(invitationRepository.existsById(99L)).thenReturn(false);

            assertThat(service.delete(99L)).isFalse();
            verify(invitationRepository, never()).deleteById(anyLong());
        }
    }

    @Test
    @DisplayName("a guest list keeps the order the repository gave it")
    void guestListOrder() {
        Event event = evening(10L, 40);
        when(invitationRepository.findByEventIdOrderByInvitedAtAsc(10L)).thenReturn(List.of(
                invitation(1L, event, person(1L, "נועה"), InvitationStatus.INVITED),
                invitation(2L, event, person(2L, "דנה"), InvitationStatus.CONFIRMED)));

        assertThat(service.findByEvent(10L))
                .extracting(InvitationDTO::getId)
                .containsExactly(1L, 2L);
    }

    @Test
    @DisplayName("one person's invitations come back newest first")
    void participantHistory() {
        Event event = evening(10L, 40);
        when(invitationRepository.findByParticipantIdOrderByInvitedAtDesc(1L)).thenReturn(List.of(
                invitation(9L, event, person(1L, "נועה"), InvitationStatus.ATTENDED)));

        assertThat(service.findByParticipant(1L))
                .singleElement()
                .extracting(InvitationDTO::getId)
                .isEqualTo(9L);
    }
}