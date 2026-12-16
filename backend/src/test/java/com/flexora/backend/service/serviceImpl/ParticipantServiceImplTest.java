package com.flexora.backend.service.serviceImpl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.web.server.ResponseStatusException;

import com.flexora.backend.dto.ParticipantDTO;
import com.flexora.backend.mapper.ParticipantMapper;
import com.flexora.backend.model.Event;
import com.flexora.backend.model.Gender;
import com.flexora.backend.model.Invitation;
import com.flexora.backend.model.InvitationStatus;
import com.flexora.backend.model.MatchPreferences;
import com.flexora.backend.model.Participant;
import com.flexora.backend.model.ParticipantSource;
import com.flexora.backend.model.ParticipantStatus;
import com.flexora.backend.repository.EventRepository;
import com.flexora.backend.repository.InvitationRepository;
import com.flexora.backend.repository.PairingRepository;
import com.flexora.backend.repository.ParticipantRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ParticipantServiceImplTest {

    @Mock private ParticipantRepository participantRepository;
    @Mock private InvitationRepository invitationRepository;
    @Mock private PairingRepository pairingRepository;
    @Mock private EventRepository eventRepository;
    @Mock private ParticipantMapper participantMapper;

    @InjectMocks private ParticipantServiceImpl service;

    @Captor private ArgumentCaptor<java.util.Collection<Long>> guestIdsCaptor;

    @BeforeEach
    void stubMapper() {
        when(participantMapper.toDto(any(Participant.class))).thenAnswer(call -> {
            Participant source = call.getArgument(0);
            ParticipantDTO dto = new ParticipantDTO();
            dto.setId(source.getId());
            dto.setFirstName(source.getFirstName());
            dto.setPhone(source.getPhone());
            return dto;
        });
    }

    private static Participant person(Long id, String firstName) {
        Participant p = new Participant();
        p.setId(id);
        p.setFirstName(firstName);
        p.setPhone("05012345" + String.format("%02d", id % 100));
        p.setGender(Gender.FEMALE);
        return p;
    }

    private static Invitation guest(Participant participant) {
        Invitation invitation = new Invitation();
        invitation.setParticipant(participant);
        return invitation;
    }

    @SuppressWarnings("unchecked")
    private static Specification<Participant> anySpec() {
        return ArgumentMatchers.any(Specification.class);
    }

    @Nested
    @DisplayName("creating a participant")
    class Saving {

        @Test
        @DisplayName("fills in the defaults a hand-typed record leaves out")
        void appliesDefaults() {
            Participant typed = new Participant();
            typed.setFirstName("נועה");
            typed.setPhone("0501234567");
            typed.setGender(Gender.FEMALE);
            typed.setStatus(null);
            typed.setSource(null);
            typed.setPreferences(null);
            when(participantRepository.existsByPhone("0501234567")).thenReturn(false);
            when(participantRepository.save(any(Participant.class))).thenAnswer(c -> c.getArgument(0));

            Participant saved = service.save(typed);

            assertThat(saved.getStatus()).isEqualTo(ParticipantStatus.LEAD);
            assertThat(saved.getSource()).isEqualTo(ParticipantSource.MANUAL);
            assertThat(saved.getPreferences()).isNotNull();
        }

        @Test
        @DisplayName("keeps a status and source that were given")
        void keepsWhatWasGiven() {
            Participant typed = person(1L, "נועה");
            typed.setStatus(ParticipantStatus.ACTIVE);
            typed.setSource(ParticipantSource.REFERRAL);
            typed.setPreferences(new MatchPreferences());
            when(participantRepository.save(any(Participant.class))).thenAnswer(c -> c.getArgument(0));

            Participant saved = service.save(typed);

            assertThat(saved.getStatus()).isEqualTo(ParticipantStatus.ACTIVE);
            assertThat(saved.getSource()).isEqualTo(ParticipantSource.REFERRAL);
        }

        @Test
        @DisplayName("refuses a record without a first name, a phone or a gender")
        void requiresTheThreeFields() {
            Participant noName = person(1L, null);
            assertThatThrownBy(() -> service.save(noName))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("firstName");

            Participant blankName = person(2L, "   ");
            assertThatThrownBy(() -> service.save(blankName))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("firstName");

            Participant noPhone = person(3L, "נועה");
            noPhone.setPhone(null);
            assertThatThrownBy(() -> service.save(noPhone))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("phone");

            Participant noGender = person(4L, "נועה");
            noGender.setGender(null);
            assertThatThrownBy(() -> service.save(noGender))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("gender");

            verify(participantRepository, never()).save(any());
        }

        @Test
        @DisplayName("refuses a phone number already in the book")
        void refusesDuplicatePhone() {
            Participant typed = person(1L, "נועה");
            when(participantRepository.existsByPhone(typed.getPhone())).thenReturn(true);

            assertThatThrownBy(() -> service.save(typed))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("phone number already exists");

            verify(participantRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("updating a participant")
    class Updating {

        @Test
        @DisplayName("applies only the fields that arrived")
        void appliesOnlyWhatArrived() {
            Participant existing = person(1L, "נועה");
            existing.setCity("תל אביב");
            existing.setNotes("אוהבת ריקוד");
            when(participantRepository.findById(1L)).thenReturn(Optional.of(existing));
            when(participantRepository.save(any(Participant.class))).thenAnswer(c -> c.getArgument(0));

            Participant changes = new Participant();
            changes.setCity("חיפה");

            Participant updated = service.update(1L, changes).orElseThrow();

            assertThat(updated.getCity()).isEqualTo("חיפה");
            assertThat(updated.getFirstName()).isEqualTo("נועה");
            assertThat(updated.getNotes()).isEqualTo("אוהבת ריקוד");
        }

        @Test
        @DisplayName("says nothing was found rather than inventing a record")
        void missingParticipant() {
            when(participantRepository.findById(99L)).thenReturn(Optional.empty());

            assertThat(service.update(99L, new Participant())).isEmpty();
            verify(participantRepository, never()).save(any());
        }

        @Test
        @DisplayName("refuses to move a phone number onto someone who already has it")
        void refusesPhoneClash() {
            Participant existing = person(1L, "נועה");
            when(participantRepository.findById(1L)).thenReturn(Optional.of(existing));
            when(participantRepository.existsByPhone("0529999999")).thenReturn(true);

            Participant changes = new Participant();
            changes.setPhone("0529999999");

            assertThatThrownBy(() -> service.update(1L, changes))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("phone number already exists");
        }

        @Test
        @DisplayName("re-sending the same phone number is not a clash")
        void sendingTheSamePhoneIsFine() {
            Participant existing = person(1L, "נועה");
            when(participantRepository.findById(1L)).thenReturn(Optional.of(existing));
            when(participantRepository.save(any(Participant.class))).thenAnswer(c -> c.getArgument(0));

            Participant changes = new Participant();
            changes.setPhone(existing.getPhone());

            assertThat(service.update(1L, changes)).isPresent();
            verify(participantRepository, never()).existsByPhone(any());
        }

        @Test
        @DisplayName("consent is taken from the request every time, present or not")
        void consentIsAlwaysCopied() {
            Participant existing = person(1L, "נועה");
            existing.setMarketingConsent(true);
            when(participantRepository.findById(1L)).thenReturn(Optional.of(existing));
            when(participantRepository.save(any(Participant.class))).thenAnswer(c -> c.getArgument(0));

            // Unlike every other field, consent is a plain boolean, so a request
            // that simply does not mention it withdraws it. Any screen sending a
            // partial update has to include it. Pinned here because the SMS run
            // reads this field and silence should not look like a refusal.
            Participant changes = new Participant();
            changes.setCity("חיפה");

            assertThat(service.update(1L, changes).orElseThrow().isMarketingConsent()).isFalse();
        }
    }

    @Nested
    @DisplayName("deleting a participant")
    class Deleting {

        @Test
        @DisplayName("deletes someone who is there")
        void deletesExisting() {
            when(participantRepository.existsById(1L)).thenReturn(true);

            assertThat(service.delete(1L)).isTrue();
            verify(participantRepository).deleteById(1L);
        }

        @Test
        @DisplayName("reports a miss instead of throwing")
        void missingIsFalse() {
            when(participantRepository.existsById(99L)).thenReturn(false);

            assertThat(service.delete(99L)).isFalse();
            verify(participantRepository, never()).deleteById(anyLong());
        }
    }

    @Nested
    @DisplayName("who has already met whom")
    class AlreadyMet {

        @Test
        @DisplayName("combines evenings attended together with private pairings")
        void combinesBothSources() {
            when(invitationRepository.findParticipantIdsAlreadyMet(1L, InvitationStatus.ATTENDED))
                    .thenReturn(List.of(2L, 3L));
            when(pairingRepository.findParticipantIdsAlreadyMet(eq(1L), any()))
                    .thenReturn(List.of(3L, 4L));
            when(participantRepository.findAllById(any()))
                    .thenReturn(List.of(person(2L, "דנה"), person(3L, "רות"), person(4L, "מיכל")));

            List<ParticipantDTO> met = service.findAlreadyMet(1L);

            assertThat(met).extracting(ParticipantDTO::getId).containsExactly(2L, 3L, 4L);
        }

        @Test
        @DisplayName("asks the database for nothing when there is nobody to ask about")
        void noOneMet() {
            when(invitationRepository.findParticipantIdsAlreadyMet(anyLong(), any())).thenReturn(List.of());
            when(pairingRepository.findParticipantIdsAlreadyMet(anyLong(), any())).thenReturn(List.of());

            assertThat(service.findAlreadyMet(1L)).isEmpty();
            verify(participantRepository, never()).findAllById(any());
        }
    }

    @Nested
    @DisplayName("suggesting people who have not met")
    class NotYetMet {

        @Test
        @DisplayName("nobody is suggested from a paused or blocked list")
        void pausedAndBlockedYieldNothing() {
            assertThat(service.findCandidatesNotYetMet(1L, ParticipantStatus.PAUSED, null, null, null)).isEmpty();
            assertThat(service.findCandidatesNotYetMet(1L, ParticipantStatus.BLOCKED, null, null, null)).isEmpty();

            verify(participantRepository, never()).findAll(anySpec());
        }

        @Test
        @DisplayName("searches once the status is one we can invite")
        void searchesOtherwise() {
            when(invitationRepository.findParticipantIdsAlreadyMet(anyLong(), any())).thenReturn(List.of(2L));
            when(pairingRepository.findParticipantIdsAlreadyMet(anyLong(), any())).thenReturn(List.of());
            when(participantRepository.findAll(anySpec())).thenReturn(List.of(person(5L, "מיכל")));

            assertThat(service.findCandidatesNotYetMet(1L, null, Gender.MALE, 25, 40))
                    .extracting(Participant::getId)
                    .containsExactly(5L);

            verify(participantRepository).findAll(anySpec());
        }
    }

    @Nested
    @DisplayName("candidates for an event")
    class EventCandidates {

        @Test
        @DisplayName("an empty guest list means nobody has met anybody yet")
        void emptyGuestList() {
            when(invitationRepository.findByEventIdOrderByInvitedAtAsc(10L)).thenReturn(List.of());
            when(eventRepository.findById(10L)).thenReturn(Optional.empty());
            when(participantRepository.findAll(anySpec()))
                    .thenReturn(List.of(person(1L, "נועה"), person(2L, "דנה")));

            List<ParticipantDTO> candidates = service.findEventCandidates(10L, null, null, null, null, null);

            assertThat(candidates).extracting(ParticipantDTO::getMetGuests).containsOnly(0L);
            verify(invitationRepository, never()).findGuestsAlreadyMetPairs(any(), any(), any());
            verify(pairingRepository, never()).findMetPairsCrossing(any(), any());
        }

        @Test
        @DisplayName("counts each guest a candidate has met, from either source, once")
        void countsMetGuests() {
            Participant guestOne = person(100L, "אורח א");
            Participant guestTwo = person(200L, "אורח ב");
            when(invitationRepository.findByEventIdOrderByInvitedAtAsc(10L))
                    .thenReturn(List.of(guest(guestOne), guest(guestTwo)));
            when(eventRepository.findById(10L)).thenReturn(Optional.empty());
            when(participantRepository.findAll(anySpec()))
                    .thenReturn(List.of(person(1L, "נועה"), person(2L, "דנה"), person(3L, "רות")));

            // נועה attended an evening with both guests; דנה met one of them on a
            // private pairing, and that same guest also turns up in the evening
            // rows, so she must still be counted once.
            when(invitationRepository.findGuestsAlreadyMetPairs(eq(10L), any(), eq(InvitationStatus.ATTENDED)))
                    .thenReturn(List.of(
                            new Object[]{1L, 100L},
                            new Object[]{1L, 200L},
                            new Object[]{2L, 100L}));
            when(pairingRepository.findMetPairsCrossing(any(), any()))
                    .thenReturn(List.of(
                            new Object[]{100L, 2L},   // guest first
                            new Object[]{3L, 200L})); // candidate first

            List<ParticipantDTO> candidates = service.findEventCandidates(10L, null, null, null, null, null);

            assertThat(candidates)
                    .extracting(ParticipantDTO::getId, ParticipantDTO::getMetGuests)
                    .containsExactly(
                            org.assertj.core.groups.Tuple.tuple(1L, 2L),
                            org.assertj.core.groups.Tuple.tuple(2L, 1L),
                            org.assertj.core.groups.Tuple.tuple(3L, 1L));
        }

        @Test
        @DisplayName("a candidate who has met nobody on the list counts zero")
        void candidateWhoMetNobody() {
            when(invitationRepository.findByEventIdOrderByInvitedAtAsc(10L))
                    .thenReturn(List.of(guest(person(100L, "אורח"))));
            when(eventRepository.findById(10L)).thenReturn(Optional.empty());
            when(participantRepository.findAll(anySpec())).thenReturn(List.of(person(7L, "תמר")));
            when(invitationRepository.findGuestsAlreadyMetPairs(any(), any(), any())).thenReturn(List.of());
            when(pairingRepository.findMetPairsCrossing(any(), any())).thenReturn(List.of());

            assertThat(service.findEventCandidates(10L, null, null, null, null, null))
                    .singleElement()
                    .extracting(ParticipantDTO::getMetGuests)
                    .isEqualTo(0L);
        }

        @Test
        @DisplayName("the same person invited twice is one guest")
        void deduplicatesTheGuestList() {
            Participant twice = person(100L, "אורח");
            when(invitationRepository.findByEventIdOrderByInvitedAtAsc(10L))
                    .thenReturn(List.of(guest(twice), guest(twice)));
            when(eventRepository.findById(10L)).thenReturn(Optional.empty());
            when(participantRepository.findAll(anySpec())).thenReturn(List.of(person(1L, "נועה")));
            when(invitationRepository.findGuestsAlreadyMetPairs(any(), any(), any())).thenReturn(List.of());
            when(pairingRepository.findMetPairsCrossing(any(), any())).thenReturn(List.of());

            service.findEventCandidates(10L, null, null, null, null, null);

            verify(invitationRepository).findGuestsAlreadyMetPairs(eq(10L), guestIdsCaptor.capture(), any());
            assertThat(guestIdsCaptor.getValue()).containsExactly(100L);
        }

        @Test
        @DisplayName("falls back to the event's own age range when none was asked for")
        void fallsBackToEventAgeRange() {
            Event event = new Event();
            event.setId(10L);
            event.setTargetAgeMin(30);
            event.setTargetAgeMax(45);
            when(invitationRepository.findByEventIdOrderByInvitedAtAsc(10L)).thenReturn(List.of());
            when(eventRepository.findById(10L)).thenReturn(Optional.of(event));
            when(participantRepository.findAll(anySpec())).thenReturn(List.of());

            // The range itself is pushed into the specification, which only the
            // database can evaluate; what this pins is that the event is
            // consulted at all when the screen sends no range of its own.
            service.findEventCandidates(10L, null, null, null, null, null);
            verify(eventRepository).findById(10L);

            // An explicit range wins, and then the event's range is irrelevant.
            service.findEventCandidates(10L, null, null, null, 20, 25);
            verify(participantRepository, org.mockito.Mockito.times(2)).findAll(anySpec());
        }
    }

    @Test
    @DisplayName("a lookup by phone is handed straight to the repository")
    void findByPhone() {
        Participant found = person(1L, "נועה");
        when(participantRepository.findByPhone("0501234567")).thenReturn(Optional.of(found));

        assertThat(service.findByPhone("0501234567")).contains(found);
    }

    @Test
    @DisplayName("a search with no filters still searches")
    void searchWithoutFilters() {
        when(participantRepository.findAll(anySpec())).thenReturn(List.of(person(1L, "נועה")));

        assertThat(service.search(null, null, null, null, null, null)).hasSize(1);
    }

    @Test
    @DisplayName("age filters are passed through as given")
    void searchWithAgeRange() {
        when(participantRepository.findAll(anySpec())).thenReturn(List.of());

        assertThat(service.search("נו", ParticipantStatus.ACTIVE, Gender.FEMALE, "חיפה", 28, 38)).isEmpty();
        verify(participantRepository).findAll(anySpec());
    }

    @Test
    @DisplayName("a birth date is not required for a participant to be searchable")
    void searchIgnoresMissingBirthDate() {
        Participant noBirthDate = person(1L, "נועה");
        noBirthDate.setBirthDate(null);
        when(participantRepository.findAll(anySpec())).thenReturn(List.of(noBirthDate));

        assertThat(service.search(null, null, null, null, null, null))
                .singleElement()
                .extracting(Participant::getAge)
                .isNull();
    }
}
