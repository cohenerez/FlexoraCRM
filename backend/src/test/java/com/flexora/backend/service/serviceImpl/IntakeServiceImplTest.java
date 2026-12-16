package com.flexora.backend.service.serviceImpl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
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
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.web.server.ResponseStatusException;

import com.flexora.backend.dto.IntakeLead;
import com.flexora.backend.dto.IntakeSubmissionDTO;
import com.flexora.backend.dto.ParticipantDTO;
import com.flexora.backend.integration.meta.IntakeRecordedEvent;
import com.flexora.backend.mapper.IntakeSubmissionMapper;
import com.flexora.backend.model.Gender;
import com.flexora.backend.model.IntakeStatus;
import com.flexora.backend.model.IntakeSubmission;
import com.flexora.backend.model.Participant;
import com.flexora.backend.model.ParticipantSource;
import com.flexora.backend.model.ParticipantStatus;
import com.flexora.backend.repository.IntakeSubmissionRepository;
import com.flexora.backend.repository.ParticipantRepository;

/**
 * Where a lead from a form becomes a person in the book.
 *
 * This is the only part of the system that writes participants without anyone
 * looking, so the rule it has to keep is: when the match is certain, act; when
 * anything disagrees, put it in front of the matchmaker rather than guess.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class IntakeServiceImplTest {

    @Mock private IntakeSubmissionRepository submissions;
    @Mock private ParticipantRepository participants;
    @Mock private IntakeSubmissionMapper mapper;
    @Mock private ApplicationEventPublisher events;

    @InjectMocks private IntakeServiceImpl service;

    @BeforeEach
    void stubCollaborators() {
        when(mapper.toDto(any(IntakeSubmission.class))).thenAnswer(call -> {
            IntakeSubmission source = call.getArgument(0);
            IntakeSubmissionDTO dto = new IntakeSubmissionDTO();
            dto.setId(source.getId());
            dto.setStatus(source.getStatus());
            dto.setReason(source.getReason());
            dto.setPhone(source.getPhone());
            dto.setEmail(source.getEmail());
            dto.setFirstName(source.getFirstName());
            dto.setParticipantId(source.getParticipantId());
            dto.setMarketingConsent(source.isMarketingConsent());
            return dto;
        });
        when(submissions.save(any(IntakeSubmission.class))).thenAnswer(c -> c.getArgument(0));
        when(participants.save(any(Participant.class))).thenAnswer(call -> {
            Participant saved = call.getArgument(0);
            if (saved.getId() == null) {
                saved.setId(500L);
            }
            return saved;
        });
    }

    private static IntakeLead lead(String firstName, String phone, Gender gender) {
        return new IntakeLead(ParticipantSource.META_LEAD_ADS, "ext-1", firstName, "כהן",
                phone, "Noa@Example.COM", gender, LocalDate.of(1992, 4, 3), "חיפה", true, "{}");
    }

    private static Participant person(Long id, String firstName, String phone) {
        Participant p = new Participant();
        p.setId(id);
        p.setFirstName(firstName);
        p.setPhone(phone);
        return p;
    }

    private IntakeSubmission submitted(IntakeLead incoming) {
        service.submit(incoming);
        ArgumentCaptor<IntakeSubmission> saved = ArgumentCaptor.forClass(IntakeSubmission.class);
        verify(submissions).save(saved.capture());
        return saved.getValue();
    }

    @Nested
    @DisplayName("recording a webhook before anything is looked at")
    class Recording {

        @Test
        @DisplayName("records a lead and wakes the worker")
        void recordsAndPublishes() {
            when(submissions.findBySourceAndExternalId(ParticipantSource.META_LEAD_ADS, "lead-1"))
                    .thenReturn(Optional.empty());
            when(submissions.save(any(IntakeSubmission.class))).thenAnswer(call -> {
                IntakeSubmission row = call.getArgument(0);
                row.setId(42L);
                return row;
            });

            assertThat(service.record(ParticipantSource.META_LEAD_ADS, "lead-1", "{\"raw\":true}")).isTrue();

            ArgumentCaptor<IntakeSubmission> saved = ArgumentCaptor.forClass(IntakeSubmission.class);
            verify(submissions).save(saved.capture());
            assertThat(saved.getValue().getStatus()).isEqualTo(IntakeStatus.PENDING_FETCH);
            verify(events).publishEvent(any(IntakeRecordedEvent.class));
        }

        @Test
        @DisplayName("a lead with no id of its own is not recorded")
        void refusesWithoutExternalId() {
            assertThat(service.record(ParticipantSource.META_LEAD_ADS, null, "{}")).isFalse();
            assertThat(service.record(ParticipantSource.META_LEAD_ADS, "  ", "{}")).isFalse();

            verify(submissions, never()).save(any());
            verify(events, never()).publishEvent(any());
        }

        @Test
        @DisplayName("the same lead delivered twice is recorded once")
        void ignoresADuplicate() {
            when(submissions.findBySourceAndExternalId(any(), eq("lead-1")))
                    .thenReturn(Optional.of(new IntakeSubmission()));

            assertThat(service.record(ParticipantSource.META_LEAD_ADS, "lead-1", "{}")).isFalse();

            verify(submissions, never()).save(any());
            verify(events, never()).publishEvent(any());
        }

        @Test
        @DisplayName("an oversized payload is cut rather than refused")
        void capsThePayload() {
            when(submissions.findBySourceAndExternalId(any(), anyString())).thenReturn(Optional.empty());
            when(submissions.save(any(IntakeSubmission.class))).thenAnswer(c -> c.getArgument(0));

            service.record(ParticipantSource.GOOGLE_FORM, "lead-2", "x".repeat(9_000));

            ArgumentCaptor<IntakeSubmission> saved = ArgumentCaptor.forClass(IntakeSubmission.class);
            verify(submissions).save(saved.capture());
            assertThat(saved.getValue().getRawPayload()).hasSize(8_000 + "… [נקטע]".length());
        }
    }

    @Nested
    @DisplayName("deciding what a lead is")
    class Deciding {

        @Test
        @DisplayName("an unknown number with a full form becomes a new lead in the book")
        void createsANewParticipant() {
            when(participants.findByPhone("0501234567")).thenReturn(Optional.empty());
            when(participants.findFirstByEmailIgnoreCase(anyString())).thenReturn(Optional.empty());

            IntakeSubmission row = submitted(lead("נועה", "050-123-4567", Gender.FEMALE));

            assertThat(row.getStatus()).isEqualTo(IntakeStatus.CREATED);
            assertThat(row.getParticipantId()).isEqualTo(500L);
            assertThat(row.getResolvedAt()).isNotNull();
            assertThat(row.getRawPayload()).isNull();

            ArgumentCaptor<Participant> created = ArgumentCaptor.forClass(Participant.class);
            verify(participants).save(created.capture());
            assertThat(created.getValue().getPhone()).isEqualTo("0501234567");
            assertThat(created.getValue().getStatus()).isEqualTo(ParticipantStatus.LEAD);
            assertThat(created.getValue().getSource()).isEqualTo(ParticipantSource.META_LEAD_ADS);
            assertThat(created.getValue().getEmail()).isEqualTo("noa@example.com");
        }

        @Test
        @DisplayName("a number nobody can be reached on goes to the matchmaker")
        void unusablePhoneNeedsReview() {
            IntakeSubmission row = submitted(lead("נועה", "not a phone", Gender.FEMALE));

            assertThat(row.getStatus()).isEqualTo(IntakeStatus.NEEDS_REVIEW);
            assertThat(row.getReason()).contains("טלפון");
            assertThat(row.getPhoneRaw()).isEqualTo("not a phone");
            verify(participants, never()).save(any());
        }

        @Test
        @DisplayName("a known number with nothing contradicting it is matched")
        void matchesByPhone() {
            Participant existing = person(7L, "נועה", "0501234567");
            existing.setLastName("כהן");
            existing.setEmail("noa@example.com");
            existing.setCity("חיפה");
            existing.setGender(Gender.FEMALE);
            existing.setBirthDate(LocalDate.of(1992, 4, 3));
            when(participants.findByPhone("0501234567")).thenReturn(Optional.of(existing));

            IntakeSubmission row = submitted(lead("נועה", "0501234567", Gender.FEMALE));

            assertThat(row.getStatus()).isEqualTo(IntakeStatus.MATCHED);
            assertThat(row.getParticipantId()).isEqualTo(7L);
            assertThat(row.getRawPayload()).isNull();
        }

        @Test
        @DisplayName("anything that disagrees with the record goes to the matchmaker, named")
        void clashNeedsReview() {
            Participant existing = person(7L, "נועית", "0501234567");
            existing.setCity("תל אביב");
            when(participants.findByPhone("0501234567")).thenReturn(Optional.of(existing));

            IntakeSubmission row = submitted(lead("נועה", "0501234567", Gender.FEMALE));

            assertThat(row.getStatus()).isEqualTo(IntakeStatus.NEEDS_REVIEW);
            assertThat(row.getReason()).contains("שם פרטי").contains("עיר");
            // The id is kept so the screen can show both sides side by side.
            assertThat(row.getParticipantId()).isEqualTo(7L);
            verify(participants, never()).save(any(Participant.class));
        }

        @Test
        @DisplayName("case and spacing are not a disagreement")
        void caseAndSpacingAreNotAClash() {
            Participant existing = person(7L, " נועה ", "0501234567");
            existing.setLastName("כהן");
            existing.setEmail("NOA@example.com");
            when(participants.findByPhone("0501234567")).thenReturn(Optional.of(existing));

            IntakeSubmission row = submitted(lead("נועה", "0501234567", Gender.FEMALE));

            assertThat(row.getStatus()).isEqualTo(IntakeStatus.MATCHED);
        }

        @Test
        @DisplayName("a different gender or birth date on the same number is a disagreement")
        void genderAndBirthDateClash() {
            Participant existing = person(7L, "נועה", "0501234567");
            existing.setLastName("כהן");
            existing.setEmail("noa@example.com");
            existing.setCity("חיפה");
            existing.setGender(Gender.MALE);
            existing.setBirthDate(LocalDate.of(1985, 1, 1));
            when(participants.findByPhone("0501234567")).thenReturn(Optional.of(existing));

            IntakeSubmission row = submitted(lead("נועה", "0501234567", Gender.FEMALE));

            assertThat(row.getStatus()).isEqualTo(IntakeStatus.NEEDS_REVIEW);
            assertThat(row.getReason()).contains("מגדר").contains("תאריך לידה");
        }

        @Test
        @DisplayName("a match fills the gaps in the record without overwriting anything")
        void fillsGapsOnly() {
            Participant existing = person(7L, "נועה", "0501234567");
            existing.setCity(null);
            existing.setEmail(null);
            existing.setGender(null);
            existing.setBirthDate(null);
            existing.setLastName("כהן");
            when(participants.findByPhone("0501234567")).thenReturn(Optional.of(existing));

            submitted(lead("נועה", "0501234567", Gender.FEMALE));

            assertThat(existing.getCity()).isEqualTo("חיפה");
            assertThat(existing.getEmail()).isEqualTo("noa@example.com");
            assertThat(existing.getGender()).isEqualTo(Gender.FEMALE);
            assertThat(existing.getBirthDate()).isEqualTo(LocalDate.of(1992, 4, 3));
            assertThat(existing.getLastName()).isEqualTo("כהן");
            verify(participants).save(existing);
        }

        @Test
        @DisplayName("a form grants consent and never takes it away")
        void consentIsOnlyEverGranted() {
            Participant consenting = person(7L, "נועה", "0501234567");
            consenting.setLastName("כהן");
            consenting.setEmail("noa@example.com");
            consenting.setCity("חיפה");
            consenting.setGender(Gender.FEMALE);
            consenting.setBirthDate(LocalDate.of(1992, 4, 3));
            consenting.setMarketingConsent(true);
            when(participants.findByPhone("0501234567")).thenReturn(Optional.of(consenting));

            IntakeLead withoutConsent = new IntakeLead(ParticipantSource.GOOGLE_FORM, "ext-9", "נועה", "כהן",
                    "0501234567", "noa@example.com", Gender.FEMALE, LocalDate.of(1992, 4, 3),
                    "חיפה", false, null);

            service.submit(withoutConsent);

            assertThat(consenting.isMarketingConsent()).isTrue();
        }

        @Test
        @DisplayName("an email on file under another number is a question, not a match")
        void emailBelongsToSomeoneElse() {
            Participant other = person(9L, "דנה", "0529999999");
            other.setLastName("לוי");
            when(participants.findByPhone("0501234567")).thenReturn(Optional.empty());
            when(participants.findFirstByEmailIgnoreCase("noa@example.com")).thenReturn(Optional.of(other));

            IntakeSubmission row = submitted(lead("נועה", "0501234567", Gender.FEMALE));

            assertThat(row.getStatus()).isEqualTo(IntakeStatus.NEEDS_REVIEW);
            assertThat(row.getReason()).contains("דנה לוי");
            verify(participants, never()).save(any(Participant.class));
        }

        @Test
        @DisplayName("a half-filled form is not turned into a participant")
        void missingFieldsNeedReview() {
            when(participants.findByPhone(anyString())).thenReturn(Optional.empty());
            when(participants.findFirstByEmailIgnoreCase(anyString())).thenReturn(Optional.empty());

            IntakeLead noName = new IntakeLead(ParticipantSource.GOOGLE_FORM, "ext-2", null, null,
                    "0501234567", null, null, null, null, false, null);

            IntakeSubmission row = submitted(noName);

            assertThat(row.getStatus()).isEqualTo(IntakeStatus.NEEDS_REVIEW);
            assertThat(row.getReason()).contains("שם פרטי").contains("מגדר");
            verify(participants, never()).save(any(Participant.class));
        }

        @Test
        @DisplayName("a lead already dealt with is left exactly as it is")
        void alreadyHandledIsLeftAlone() {
            IntakeSubmission handled = new IntakeSubmission();
            handled.setId(3L);
            handled.setStatus(IntakeStatus.CREATED);
            handled.setParticipantId(7L);
            when(submissions.findBySourceAndExternalId(ParticipantSource.META_LEAD_ADS, "ext-1"))
                    .thenReturn(Optional.of(handled));
            when(participants.findById(7L)).thenReturn(Optional.of(person(7L, "נועה", "0501234567")));

            IntakeSubmissionDTO dto = service.submit(lead("נועה", "0501234567", Gender.FEMALE));

            assertThat(dto.getStatus()).isEqualTo(IntakeStatus.CREATED);
            verify(submissions, never()).save(any());
            verify(participants, never()).save(any(Participant.class));
        }

        @Test
        @DisplayName("a lead still waiting to be fetched is reconsidered")
        void pendingIsReconsidered() {
            IntakeSubmission pending = new IntakeSubmission();
            pending.setId(3L);
            pending.setStatus(IntakeStatus.PENDING_FETCH);
            pending.setLastError("timed out");
            when(submissions.findBySourceAndExternalId(ParticipantSource.META_LEAD_ADS, "ext-1"))
                    .thenReturn(Optional.of(pending));
            when(participants.findByPhone("0501234567")).thenReturn(Optional.empty());
            when(participants.findFirstByEmailIgnoreCase(anyString())).thenReturn(Optional.empty());

            service.submit(lead("נועה", "0501234567", Gender.FEMALE));

            assertThat(pending.getStatus()).isEqualTo(IntakeStatus.CREATED);
            assertThat(pending.getLastError()).isNull();
            assertThat(pending.getClaimedAt()).isNull();
        }
    }

    @Nested
    @DisplayName("what the matchmaker decides by hand")
    class ByHand {

        private IntakeSubmission pendingReview() {
            IntakeSubmission row = new IntakeSubmission();
            row.setId(3L);
            row.setStatus(IntakeStatus.NEEDS_REVIEW);
            row.setFirstName("נועה");
            row.setLastName("כהן");
            row.setPhone("0501234567");
            row.setEmail("noa@example.com");
            row.setCity("חיפה");
            row.setGender(Gender.FEMALE);
            row.setBirthDate(LocalDate.of(1992, 4, 3));
            row.setRawPayload("{}");
            return row;
        }

        @Test
        @DisplayName("creating from a submission uses the form unless she typed something else")
        void overridesWinOverTheForm() {
            IntakeSubmission row = pendingReview();
            when(submissions.findById(3L)).thenReturn(Optional.of(row));
            when(participants.existsByPhone(anyString())).thenReturn(false);

            ParticipantDTO overrides = new ParticipantDTO();
            overrides.setFirstName("נועית");
            overrides.setStatus(ParticipantStatus.ACTIVE);

            service.createParticipant(3L, overrides);

            ArgumentCaptor<Participant> created = ArgumentCaptor.forClass(Participant.class);
            verify(participants).save(created.capture());
            assertThat(created.getValue().getFirstName()).isEqualTo("נועית");
            assertThat(created.getValue().getLastName()).isEqualTo("כהן");
            assertThat(created.getValue().getStatus()).isEqualTo(ParticipantStatus.ACTIVE);
            assertThat(row.getStatus()).isEqualTo(IntakeStatus.CREATED);
            assertThat(row.getRawPayload()).isNull();
        }

        @Test
        @DisplayName("creating with nothing typed falls back to the form entirely")
        void noOverridesUsesTheForm() {
            IntakeSubmission row = pendingReview();
            when(submissions.findById(3L)).thenReturn(Optional.of(row));
            when(participants.existsByPhone(anyString())).thenReturn(false);

            service.createParticipant(3L, null);

            ArgumentCaptor<Participant> created = ArgumentCaptor.forClass(Participant.class);
            verify(participants).save(created.capture());
            assertThat(created.getValue().getFirstName()).isEqualTo("נועה");
            assertThat(created.getValue().getStatus()).isEqualTo(ParticipantStatus.LEAD);
        }

        @Test
        @DisplayName("refuses to create without a name, a gender or a phone")
        void refusesIncomplete() {
            IntakeSubmission row = pendingReview();
            row.setFirstName(null);
            row.setGender(null);
            when(submissions.findById(3L)).thenReturn(Optional.of(row));

            assertThatThrownBy(() -> service.createParticipant(3L, null))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("שדות חובה");

            verify(participants, never()).save(any(Participant.class));
        }

        @Test
        @DisplayName("refuses to create a second record on the same number")
        void refusesDuplicatePhone() {
            when(submissions.findById(3L)).thenReturn(Optional.of(pendingReview()));
            when(participants.existsByPhone("0501234567")).thenReturn(true);

            assertThatThrownBy(() -> service.createParticipant(3L, null))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("כבר קיים");

            verify(participants, never()).save(any(Participant.class));
        }

        @Test
        @DisplayName("attaching to an existing person fills their gaps")
        void applyToParticipant() {
            IntakeSubmission row = pendingReview();
            Participant existing = person(7L, "נועה", "0501234567");
            when(submissions.findById(3L)).thenReturn(Optional.of(row));
            when(participants.findById(7L)).thenReturn(Optional.of(existing));

            service.applyToParticipant(3L, 7L);

            assertThat(existing.getCity()).isEqualTo("חיפה");
            assertThat(row.getStatus()).isEqualTo(IntakeStatus.MATCHED);
            assertThat(row.getParticipantId()).isEqualTo(7L);
        }

        @Test
        @DisplayName("refuses to attach to someone who does not exist")
        void applyToMissingParticipant() {
            when(submissions.findById(3L)).thenReturn(Optional.of(pendingReview()));
            when(participants.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.applyToParticipant(3L, 99L))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("משתתף לא נמצא");
        }

        @Test
        @DisplayName("a dismissed submission is closed and its payload forgotten")
        void dismiss() {
            IntakeSubmission row = pendingReview();
            when(submissions.findById(3L)).thenReturn(Optional.of(row));

            service.dismiss(3L);

            assertThat(row.getStatus()).isEqualTo(IntakeStatus.DISMISSED);
            assertThat(row.getResolvedAt()).isNotNull();
            assertThat(row.getRawPayload()).isNull();
        }

        @Test
        @DisplayName("a submission already dealt with cannot be dealt with twice")
        void refusesSecondDecision() {
            IntakeSubmission handled = pendingReview();
            handled.setStatus(IntakeStatus.CREATED);
            when(submissions.findById(3L)).thenReturn(Optional.of(handled));

            assertThatThrownBy(() -> service.dismiss(3L))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("כבר טופלה");
            assertThatThrownBy(() -> service.createParticipant(3L, null))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("כבר טופלה");
            assertThatThrownBy(() -> service.applyToParticipant(3L, 7L))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("כבר טופלה");
        }

        @Test
        @DisplayName("refuses a submission that does not exist")
        void refusesMissingSubmission() {
            when(submissions.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.dismiss(99L))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("הגשה לא נמצאה");
        }
    }

    @Nested
    @DisplayName("the review queue")
    class Listing {

        @Test
        @DisplayName("without a status, the most recent submissions")
        void listsRecent() {
            when(submissions.findTop200ByOrderByReceivedAtDesc()).thenReturn(List.of(new IntakeSubmission()));

            assertThat(service.list(null)).hasSize(1);
            verify(submissions, never()).findByStatusOrderByReceivedAtDesc(any());
        }

        @Test
        @DisplayName("with a status, only that part of the queue")
        void listsByStatus() {
            when(submissions.findByStatusOrderByReceivedAtDesc(IntakeStatus.NEEDS_REVIEW))
                    .thenReturn(List.of(new IntakeSubmission(), new IntakeSubmission()));

            assertThat(service.list(IntakeStatus.NEEDS_REVIEW)).hasSize(2);
            verify(submissions, never()).findTop200ByOrderByReceivedAtDesc();
        }

        @Test
        @DisplayName("the badge counts only what is waiting for her")
        void pendingCount() {
            when(submissions.countByStatus(IntakeStatus.NEEDS_REVIEW)).thenReturn(4L);

            assertThat(service.pendingCount()).isEqualTo(4L);
        }

        @Test
        @DisplayName("a submission with no match recorded is still shown against a known number")
        void findsTheLikelyPersonByPhone() {
            IntakeSubmission row = new IntakeSubmission();
            row.setId(3L);
            row.setStatus(IntakeStatus.NEEDS_REVIEW);
            row.setPhone("0501234567");
            Participant existing = person(7L, "נועה", "0501234567");
            existing.setLastName("כהן");
            when(submissions.findByStatusOrderByReceivedAtDesc(IntakeStatus.NEEDS_REVIEW))
                    .thenReturn(List.of(row));
            when(participants.findByPhone("0501234567")).thenReturn(Optional.of(existing));
            when(participants.findById(7L)).thenReturn(Optional.of(existing));

            assertThat(service.list(IntakeStatus.NEEDS_REVIEW))
                    .singleElement()
                    .satisfies(dto -> {
                        assertThat(dto.getMatchedParticipantId()).isEqualTo(7L);
                        assertThat(dto.getMatchedParticipantName()).isEqualTo("נועה כהן");
                    });
        }

        @Test
        @DisplayName("a submission with no phone at all is shown on its own")
        void noPhoneNoLookup() {
            IntakeSubmission row = new IntakeSubmission();
            row.setId(3L);
            row.setStatus(IntakeStatus.NEEDS_REVIEW);
            when(submissions.findByStatusOrderByReceivedAtDesc(any())).thenReturn(List.of(row));

            assertThat(service.list(IntakeStatus.NEEDS_REVIEW))
                    .singleElement()
                    .extracting(IntakeSubmissionDTO::getMatchedParticipantId)
                    .isNull();
            verify(participants, never()).findById(anyLong());
        }
    }
}
