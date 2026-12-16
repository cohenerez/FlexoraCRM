package com.flexora.backend.service.serviceImpl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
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

import com.flexora.backend.dto.PairingDTO;
import com.flexora.backend.dto.PairingRequest;
import com.flexora.backend.mapper.PairingMapper;
import com.flexora.backend.model.Event;
import com.flexora.backend.model.Pairing;
import com.flexora.backend.model.PairingOrigin;
import com.flexora.backend.model.PairingStatus;
import com.flexora.backend.model.Participant;
import com.flexora.backend.repository.EventRepository;
import com.flexora.backend.repository.PairingRepository;
import com.flexora.backend.repository.ParticipantRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PairingServiceImplTest {

    @Mock private PairingRepository pairingRepository;
    @Mock private ParticipantRepository participantRepository;
    @Mock private EventRepository eventRepository;
    @Mock private PairingMapper pairingMapper;

    @InjectMocks private PairingServiceImpl service;

    @BeforeEach
    void stubMapper() {
        when(pairingMapper.toDto(any(Pairing.class))).thenAnswer(call -> {
            Pairing source = call.getArgument(0);
            PairingDTO dto = new PairingDTO();
            dto.setId(source.getId());
            dto.setStatus(source.getStatus());
            dto.setOrigin(source.getOrigin());
            dto.setMetOn(source.getMetOn());
            dto.setDetailsSharedAt(source.getDetailsSharedAt());
            dto.setNotes(source.getNotes());
            if (source.getParticipantA() != null) {
                dto.setParticipantAId(source.getParticipantA().getId());
            }
            if (source.getParticipantB() != null) {
                dto.setParticipantBId(source.getParticipantB().getId());
            }
            if (source.getSourceEvent() != null) {
                dto.setSourceEventId(source.getSourceEvent().getId());
            }
            return dto;
        });
    }

    private static Participant person(Long id, String firstName) {
        Participant p = new Participant();
        p.setId(id);
        p.setFirstName(firstName);
        return p;
    }

    private static PairingRequest request(Long aId, Long bId) {
        PairingRequest request = new PairingRequest();
        request.setParticipantAId(aId);
        request.setParticipantBId(bId);
        return request;
    }

    private void bothPeopleExist() {
        when(participantRepository.findById(1L)).thenReturn(Optional.of(person(1L, "נועה")));
        when(participantRepository.findById(2L)).thenReturn(Optional.of(person(2L, "יוסי")));
        when(pairingRepository.save(any(Pairing.class))).thenAnswer(c -> c.getArgument(0));
    }

    @Nested
    @DisplayName("suggesting a match")
    class Creating {

        @Test
        @DisplayName("a new match is a suggestion from the matchmaker")
        void defaults() {
            bothPeopleExist();
            when(pairingRepository.findOpenBetween(1L, 2L, PairingStatus.CLOSED)).thenReturn(Optional.empty());

            PairingDTO dto = service.create(request(1L, 2L));

            assertThat(dto.getStatus()).isEqualTo(PairingStatus.SUGGESTED);
            assertThat(dto.getOrigin()).isEqualTo(PairingOrigin.MATCHMAKER);
            assertThat(dto.getDetailsSharedAt()).isNull();
        }

        @Test
        @DisplayName("the two are always stored lowest id first, whichever way round they came")
        void ordersTheTwoConsistently() {
            bothPeopleExist();
            when(pairingRepository.findOpenBetween(anyLong(), anyLong(), any())).thenReturn(Optional.empty());

            PairingDTO dto = service.create(request(2L, 1L));

            assertThat(dto.getParticipantAId()).isEqualTo(1L);
            assertThat(dto.getParticipantBId()).isEqualTo(2L);
            verify(pairingRepository).findOpenBetween(1L, 2L, PairingStatus.CLOSED);
        }

        @Test
        @DisplayName("refuses a request with only one person")
        void requiresTwoPeople() {
            assertThatThrownBy(() -> service.create(null))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("Two participants");
            assertThatThrownBy(() -> service.create(request(1L, null)))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("Two participants");
            assertThatThrownBy(() -> service.create(request(null, 2L)))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("Two participants");

            verify(pairingRepository, never()).save(any());
        }

        @Test
        @DisplayName("refuses to pair someone with themselves")
        void refusesSelfPairing() {
            assertThatThrownBy(() -> service.create(request(1L, 1L)))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("paired with themselves");

            verify(pairingRepository, never()).save(any());
        }

        @Test
        @DisplayName("refuses a second open match between the same two")
        void refusesSecondOpenPairing() {
            when(pairingRepository.findOpenBetween(1L, 2L, PairingStatus.CLOSED))
                    .thenReturn(Optional.of(new Pairing()));

            assertThatThrownBy(() -> service.create(request(1L, 2L)))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("already have an open pairing");

            verify(pairingRepository, never()).save(any());
        }

        @Test
        @DisplayName("refuses a participant who does not exist")
        void refusesMissingParticipant() {
            when(pairingRepository.findOpenBetween(anyLong(), anyLong(), any())).thenReturn(Optional.empty());
            when(participantRepository.findById(1L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.create(request(1L, 2L)))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("Participant not found");
        }

        @Test
        @DisplayName("refuses an evening that does not exist")
        void refusesMissingSourceEvent() {
            bothPeopleExist();
            when(pairingRepository.findOpenBetween(anyLong(), anyLong(), any())).thenReturn(Optional.empty());
            when(eventRepository.findById(77L)).thenReturn(Optional.empty());

            PairingRequest request = request(1L, 2L);
            request.setSourceEventId(77L);

            assertThatThrownBy(() -> service.create(request))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("Event not found");
        }

        @Test
        @DisplayName("a match made at an evening remembers which one")
        void remembersTheEvening() {
            Event event = new Event();
            event.setId(77L);
            event.setTitle("ערב היכרות");
            bothPeopleExist();
            when(pairingRepository.findOpenBetween(anyLong(), anyLong(), any())).thenReturn(Optional.empty());
            when(eventRepository.findById(77L)).thenReturn(Optional.of(event));

            PairingRequest request = request(1L, 2L);
            request.setSourceEventId(77L);
            request.setOrigin(PairingOrigin.EVENT);

            PairingDTO dto = service.create(request);

            assertThat(dto.getSourceEventId()).isEqualTo(77L);
            assertThat(dto.getOrigin()).isEqualTo(PairingOrigin.EVENT);
        }

        @Test
        @DisplayName("a match created past the suggestion stage is stamped as shared")
        void stampsWhenCreatedBeyondSuggested() {
            bothPeopleExist();
            when(pairingRepository.findOpenBetween(anyLong(), anyLong(), any())).thenReturn(Optional.empty());

            PairingRequest request = request(1L, 2L);
            request.setStatus(PairingStatus.MET);
            request.setMetOn(LocalDate.now().minusDays(3));

            PairingDTO dto = service.create(request);

            assertThat(dto.getStatus()).isEqualTo(PairingStatus.MET);
            assertThat(dto.getDetailsSharedAt()).isNotNull();
        }
    }

    @Nested
    @DisplayName("sharing the two sets of details")
    class SharingDetails {

        @Test
        @DisplayName("a suggestion becomes shared and is stamped")
        void movesSuggestedToShared() {
            Pairing pairing = new Pairing();
            pairing.setId(5L);
            pairing.setStatus(PairingStatus.SUGGESTED);
            when(pairingRepository.findById(5L)).thenReturn(Optional.of(pairing));
            when(pairingRepository.save(any(Pairing.class))).thenAnswer(c -> c.getArgument(0));

            PairingDTO dto = service.shareDetails(5L);

            assertThat(dto.getStatus()).isEqualTo(PairingStatus.DETAILS_SHARED);
            assertThat(dto.getDetailsSharedAt()).isNotNull();
        }

        @Test
        @DisplayName("sharing again keeps the first time it happened")
        void keepsTheOriginalTimestamp() {
            LocalDateTime firstTime = LocalDateTime.now().minusDays(4);
            Pairing pairing = new Pairing();
            pairing.setId(5L);
            pairing.setStatus(PairingStatus.MET);
            pairing.setDetailsSharedAt(firstTime);
            when(pairingRepository.findById(5L)).thenReturn(Optional.of(pairing));
            when(pairingRepository.save(any(Pairing.class))).thenAnswer(c -> c.getArgument(0));

            PairingDTO dto = service.shareDetails(5L);

            assertThat(dto.getDetailsSharedAt()).isEqualTo(firstTime);
            assertThat(dto.getStatus()).isEqualTo(PairingStatus.MET);
        }

        @Test
        @DisplayName("refuses a match that does not exist")
        void refusesMissingPairing() {
            when(pairingRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.shareDetails(99L))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("Pairing not found");
        }
    }

    @Nested
    @DisplayName("updating a match")
    class Updating {

        @Test
        @DisplayName("applies only the fields that arrived")
        void appliesOnlyWhatArrived() {
            Pairing pairing = new Pairing();
            pairing.setId(5L);
            pairing.setStatus(PairingStatus.DETAILS_SHARED);
            pairing.setNotes("נראה מבטיח");
            when(pairingRepository.findById(5L)).thenReturn(Optional.of(pairing));
            when(pairingRepository.save(any(Pairing.class))).thenAnswer(c -> c.getArgument(0));

            PairingRequest request = new PairingRequest();
            request.setMetOn(LocalDate.now().minusDays(1));

            PairingDTO dto = service.update(5L, request);

            assertThat(dto.getMetOn()).isEqualTo(LocalDate.now().minusDays(1));
            assertThat(dto.getStatus()).isEqualTo(PairingStatus.DETAILS_SHARED);
            assertThat(dto.getNotes()).isEqualTo("נראה מבטיח");
        }

        @Test
        @DisplayName("an empty request changes nothing")
        void emptyRequestChangesNothing() {
            Pairing pairing = new Pairing();
            pairing.setId(5L);
            pairing.setStatus(PairingStatus.SUGGESTED);
            when(pairingRepository.findById(5L)).thenReturn(Optional.of(pairing));

            PairingDTO dto = service.update(5L, null);

            assertThat(dto.getStatus()).isEqualTo(PairingStatus.SUGGESTED);
            verify(pairingRepository, never()).save(any());
        }

        @Test
        @DisplayName("moving a suggestion forward stamps when details went out")
        void movingForwardStamps() {
            Pairing pairing = new Pairing();
            pairing.setId(5L);
            pairing.setStatus(PairingStatus.SUGGESTED);
            when(pairingRepository.findById(5L)).thenReturn(Optional.of(pairing));
            when(pairingRepository.save(any(Pairing.class))).thenAnswer(c -> c.getArgument(0));

            PairingRequest request = new PairingRequest();
            request.setStatus(PairingStatus.MET);

            assertThat(service.update(5L, request).getDetailsSharedAt()).isNotNull();
        }

        @Test
        @DisplayName("a match left as a suggestion is not stamped")
        void stillSuggestedIsNotStamped() {
            Pairing pairing = new Pairing();
            pairing.setId(5L);
            pairing.setStatus(PairingStatus.SUGGESTED);
            when(pairingRepository.findById(5L)).thenReturn(Optional.of(pairing));
            when(pairingRepository.save(any(Pairing.class))).thenAnswer(c -> c.getArgument(0));

            PairingRequest request = new PairingRequest();
            request.setNotes("לחשוב על זה שוב");

            assertThat(service.update(5L, request).getDetailsSharedAt()).isNull();
        }

        @Test
        @DisplayName("the two people cannot be swapped by an update")
        void cannotChangeTheTwoPeople() {
            Pairing pairing = new Pairing();
            pairing.setId(5L);
            pairing.setParticipantA(person(1L, "נועה"));
            pairing.setParticipantB(person(2L, "יוסי"));
            when(pairingRepository.findById(5L)).thenReturn(Optional.of(pairing));
            when(pairingRepository.save(any(Pairing.class))).thenAnswer(c -> c.getArgument(0));

            PairingDTO dto = service.update(5L, request(8L, 9L));

            assertThat(dto.getParticipantAId()).isEqualTo(1L);
            assertThat(dto.getParticipantBId()).isEqualTo(2L);
        }
    }

    @Nested
    @DisplayName("listing matches")
    class Listing {

        @Test
        @DisplayName("without a status, everything comes back")
        void listsEverything() {
            when(pairingRepository.findAll()).thenReturn(List.of(new Pairing(), new Pairing()));

            assertThat(service.findAll(null)).hasSize(2);
            verify(pairingRepository, never()).findByStatusOrderByCreatedAtDesc(any());
        }

        @Test
        @DisplayName("with a status, only that column of the board")
        void listsByStatus() {
            when(pairingRepository.findByStatusOrderByCreatedAtDesc(PairingStatus.MET))
                    .thenReturn(List.of(new Pairing()));

            assertThat(service.findAll(PairingStatus.MET)).hasSize(1);
            verify(pairingRepository, never()).findAll();
        }

        @Test
        @DisplayName("one person's matches are looked up by that person")
        void listsByParticipant() {
            when(pairingRepository.findByParticipant(1L)).thenReturn(List.of(new Pairing()));

            assertThat(service.findByParticipant(1L)).hasSize(1);

            ArgumentCaptor<Long> id = ArgumentCaptor.forClass(Long.class);
            verify(pairingRepository).findByParticipant(id.capture());
            assertThat(id.getValue()).isEqualTo(1L);
        }

        @Test
        @DisplayName("matches made at an evening are looked up by that evening")
        void listsByEvent() {
            when(pairingRepository.findBySourceEventIdOrderByCreatedAtDesc(77L))
                    .thenReturn(List.of(new Pairing()));

            assertThat(service.findByEvent(77L)).hasSize(1);
        }

        @Test
        @DisplayName("fetching one that does not exist is refused")
        void getMissing() {
            when(pairingRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.get(99L))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("Pairing not found");
        }
    }

    @Nested
    @DisplayName("deleting a match")
    class Deleting {

        @Test
        void deletesExisting() {
            when(pairingRepository.existsById(5L)).thenReturn(true);

            assertThat(service.delete(5L)).isTrue();
            verify(pairingRepository).deleteById(5L);
        }

        @Test
        void missingIsFalse() {
            when(pairingRepository.existsById(99L)).thenReturn(false);

            assertThat(service.delete(99L)).isFalse();
            verify(pairingRepository, never()).deleteById(anyLong());
        }
    }

    @Test
    @DisplayName("clearing the source evening is possible, but only by sending nothing")
    void sourceEventIsOnlyChangedWhenSent() {
        Event event = new Event();
        event.setId(77L);
        Pairing pairing = new Pairing();
        pairing.setId(5L);
        pairing.setSourceEvent(event);
        when(pairingRepository.findById(5L)).thenReturn(Optional.of(pairing));
        when(pairingRepository.save(any(Pairing.class))).thenAnswer(c -> c.getArgument(0));

        // A null sourceEventId is "no change", not "clear it" — the same rule as
        // every other field on this request. Detaching a match from its evening
        // is therefore not something the update endpoint can do.
        PairingDTO dto = service.update(5L, new PairingRequest());

        assertThat(dto.getSourceEventId()).isEqualTo(77L);
        verify(eventRepository, never()).findById(eq(77L));
    }
}
