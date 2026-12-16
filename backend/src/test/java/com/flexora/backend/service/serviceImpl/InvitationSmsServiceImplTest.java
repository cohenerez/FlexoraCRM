package com.flexora.backend.service.serviceImpl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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

import com.flexora.backend.integration.sms.SmsDeliveryException;
import com.flexora.backend.integration.sms.SmsRejectedException;
import com.flexora.backend.integration.spi.SmsGateway;
import com.flexora.backend.model.Event;
import com.flexora.backend.model.Invitation;
import com.flexora.backend.model.Participant;
import com.flexora.backend.repository.EventRepository;
import com.flexora.backend.repository.InvitationRepository;

/**
 * The invitation run.
 *
 * Every number on a guest list costs money and some of them must never be
 * texted at all, so the accounting here matters as much as the sending: who
 * was skipped, why, and whether a failure will be tried again.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InvitationSmsServiceImplTest {

    @Mock private InvitationRepository invitationRepository;
    @Mock private EventRepository eventRepository;
    @Mock private SmsGateway smsGateway;

    @InjectMocks private InvitationSmsServiceImpl service;

    private static Event evening(Long id, String title, String location) {
        Event event = new Event();
        event.setId(id);
        event.setTitle(title);
        event.setLocation(location);
        event.setStartsAt(LocalDateTime.of(2027, 1, 20, 20, 0));
        return event;
    }

    private static Invitation guest(Long id, String firstName, String phone, boolean consent) {
        Participant participant = new Participant();
        participant.setId(id);
        participant.setFirstName(firstName);
        participant.setPhone(phone);
        participant.setMarketingConsent(consent);

        Invitation invitation = new Invitation();
        invitation.setId(id);
        invitation.setParticipant(participant);
        return invitation;
    }

    private void configured() {
        when(smsGateway.isConfigured()).thenReturn(true);
    }

    @Test
    @DisplayName("whether the feature is available comes straight from the provider")
    void isConfiguredDelegates() {
        when(smsGateway.isConfigured()).thenReturn(false);
        assertThat(service.isConfigured()).isFalse();

        when(smsGateway.isConfigured()).thenReturn(true);
        assertThat(service.isConfigured()).isTrue();
    }

    @Nested
    @DisplayName("sending for one evening")
    class SendForEvent {

        @Test
        @DisplayName("refuses an evening that does not exist")
        void refusesMissingEvent() {
            when(eventRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.sendForEvent(99L, null))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("Event not found");

            verify(smsGateway, never()).send(anyString(), anyString(), anyString());
        }

        @Test
        @DisplayName("refuses to run with no provider set up")
        void refusesWithoutProvider() {
            when(eventRepository.findById(10L)).thenReturn(Optional.of(evening(10L, "ערב", null)));
            when(smsGateway.isConfigured()).thenReturn(false);

            assertThatThrownBy(() -> service.sendForEvent(10L, null))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("No SMS provider");

            verify(invitationRepository, never()).findByEventIdOrderByInvitedAtAsc(anyLong());
        }

        @Test
        @DisplayName("sends to everyone who may be texted and reports the tally")
        void sendsAndReports() {
            Event event = evening(10L, "ערב היכרות", "תל אביב");
            Invitation willing = guest(1L, "נועה", "0501234567", true);
            Invitation noConsent = guest(2L, "דנה", "0502222222", false);
            Invitation badPhone = guest(3L, "רות", "03-1234567", true);
            Invitation alreadySent = guest(4L, "מיכל", "0504444444", true);
            alreadySent.setSmsSentAt(LocalDateTime.now().minusDays(1));

            configured();
            when(eventRepository.findById(10L)).thenReturn(Optional.of(event));
            when(invitationRepository.findByEventIdOrderByInvitedAtAsc(10L))
                    .thenReturn(List.of(willing, noConsent, badPhone, alreadySent));

            Map<String, Object> report = service.sendForEvent(10L, null);

            assertThat(report).containsExactly(
                    org.assertj.core.api.Assertions.entry("sent", 1),
                    org.assertj.core.api.Assertions.entry("failed", 0),
                    org.assertj.core.api.Assertions.entry("skippedNoConsent", 1),
                    org.assertj.core.api.Assertions.entry("skippedNoPhone", 1),
                    org.assertj.core.api.Assertions.entry("skippedAlreadySent", 1));

            verify(smsGateway).send(eq("0501234567"), anyString(), anyString());
            verify(smsGateway, never()).send(eq("0502222222"), anyString(), anyString());
            verify(smsGateway, never()).send(eq("03-1234567"), anyString(), anyString());
        }

        @Test
        @DisplayName("a sent message is stamped so a second run does not repeat it")
        void stampsWhatWasSent() {
            Invitation willing = guest(1L, "נועה", "0501234567", true);
            configured();
            when(eventRepository.findById(10L)).thenReturn(Optional.of(evening(10L, "ערב", null)));
            when(invitationRepository.findByEventIdOrderByInvitedAtAsc(10L)).thenReturn(List.of(willing));

            service.sendForEvent(10L, null);

            assertThat(willing.getSmsSentAt()).isNotNull();
            assertThat(willing.getSmsError()).isNull();
            verify(invitationRepository).save(willing);
        }

        @Test
        @DisplayName("the evening is stamped once the run has happened")
        void stampsTheEvening() {
            Event event = evening(10L, "ערב", null);
            configured();
            when(eventRepository.findById(10L)).thenReturn(Optional.of(event));
            when(invitationRepository.findByEventIdOrderByInvitedAtAsc(10L)).thenReturn(List.of());

            service.sendForEvent(10L, null);

            assertThat(event.getInvitesSentAt()).isNotNull();
            verify(eventRepository).save(event);
        }

        @Test
        @DisplayName("a number that will never accept it is not tried again")
        void permanentRejectionIsNotRetried() {
            Invitation kosherHandset = guest(1L, "יוסי", "0501234567", true);
            configured();
            when(eventRepository.findById(10L)).thenReturn(Optional.of(evening(10L, "ערב", null)));
            when(invitationRepository.findByEventIdOrderByInvitedAtAsc(10L)).thenReturn(List.of(kosherHandset));
            doThrow(new SmsRejectedException("KOSHER"))
                    .when(smsGateway).send(anyString(), anyString(), anyString());

            Map<String, Object> report = service.sendForEvent(10L, null);

            assertThat(report).containsEntry("failed", 1).containsEntry("sent", 0);
            assertThat(kosherHandset.getSmsError()).contains("KOSHER");
            // Stamped even though it failed: retrying a refusal costs money and
            // changes nothing, so the stamp is what keeps the next run off it.
            assertThat(kosherHandset.getSmsSentAt()).isNotNull();
        }

        @Test
        @DisplayName("a passing failure is left open for the next run")
        void temporaryFailureIsRetried() {
            Invitation invitation = guest(1L, "נועה", "0501234567", true);
            configured();
            when(eventRepository.findById(10L)).thenReturn(Optional.of(evening(10L, "ערב", null)));
            when(invitationRepository.findByEventIdOrderByInvitedAtAsc(10L)).thenReturn(List.of(invitation));
            doThrow(new SmsDeliveryException("timeout"))
                    .when(smsGateway).send(anyString(), anyString(), anyString());

            Map<String, Object> report = service.sendForEvent(10L, null);

            assertThat(report).containsEntry("failed", 1);
            assertThat(invitation.getSmsError()).contains("timeout");
            assertThat(invitation.getSmsSentAt()).isNull();
        }

        @Test
        @DisplayName("one failure does not stop the rest of the list")
        void oneFailureDoesNotStopTheRun() {
            Invitation first = guest(1L, "נועה", "0501111111", true);
            Invitation second = guest(2L, "דנה", "0502222222", true);
            configured();
            when(eventRepository.findById(10L)).thenReturn(Optional.of(evening(10L, "ערב", null)));
            when(invitationRepository.findByEventIdOrderByInvitedAtAsc(10L)).thenReturn(List.of(first, second));
            doThrow(new SmsDeliveryException("timeout"))
                    .when(smsGateway).send(eq("0501111111"), anyString(), anyString());
            doNothing().when(smsGateway).send(eq("0502222222"), anyString(), anyString());

            Map<String, Object> report = service.sendForEvent(10L, null);

            assertThat(report).containsEntry("sent", 1).containsEntry("failed", 1);
            assertThat(second.getSmsSentAt()).isNotNull();
        }

        @Test
        @DisplayName("a failure with nothing to say still records something readable")
        void nullMessageBecomesReadable() {
            Invitation invitation = guest(1L, "נועה", "0501234567", true);
            configured();
            when(eventRepository.findById(10L)).thenReturn(Optional.of(evening(10L, "ערב", null)));
            when(invitationRepository.findByEventIdOrderByInvitedAtAsc(10L)).thenReturn(List.of(invitation));
            doThrow(new SmsDeliveryException(null))
                    .when(smsGateway).send(anyString(), anyString(), anyString());

            service.sendForEvent(10L, null);

            assertThat(invitation.getSmsError()).isEqualTo("שליחה נכשלה");
        }

        @Test
        @DisplayName("a very long failure message is cut to fit the column")
        void longMessageIsTrimmed() {
            Invitation invitation = guest(1L, "נועה", "0501234567", true);
            configured();
            when(eventRepository.findById(10L)).thenReturn(Optional.of(evening(10L, "ערב", null)));
            when(invitationRepository.findByEventIdOrderByInvitedAtAsc(10L)).thenReturn(List.of(invitation));
            doThrow(new SmsDeliveryException("x".repeat(400)))
                    .when(smsGateway).send(anyString(), anyString(), anyString());

            service.sendForEvent(10L, null);

            assertThat(invitation.getSmsError()).hasSize(300);
        }

        @Test
        @DisplayName("every message carries a reference back to its guest")
        void sendsWithAReference() {
            Invitation invitation = guest(7L, "נועה", "0501234567", true);
            configured();
            when(eventRepository.findById(10L)).thenReturn(Optional.of(evening(10L, "ערב", null)));
            when(invitationRepository.findByEventIdOrderByInvitedAtAsc(10L)).thenReturn(List.of(invitation));

            service.sendForEvent(10L, null);

            verify(smsGateway).send(anyString(), anyString(), eq("event-10-invitation-7"));
        }
    }

    @Nested
    @DisplayName("what the message says")
    class Template {

        private String sentTextFor(Event event, String template, String firstName, String lastName) {
            Invitation invitation = guest(1L, firstName, "0501234567", true);
            invitation.getParticipant().setLastName(lastName);
            configured();
            when(eventRepository.findById(event.getId())).thenReturn(Optional.of(event));
            when(invitationRepository.findByEventIdOrderByInvitedAtAsc(event.getId()))
                    .thenReturn(List.of(invitation));

            service.sendForEvent(event.getId(), template);

            ArgumentCaptor<String> text = ArgumentCaptor.forClass(String.class);
            verify(smsGateway).send(anyString(), text.capture(), anyString());
            return text.getValue();
        }

        @Test
        @DisplayName("the default message greets the guest by name")
        void defaultTemplate() {
            String text = sentTextFor(evening(10L, "ערב היכרות", "תל אביב"), null, "נועה", "לוי");

            assertThat(text).contains("נועה לוי").contains("בתל אביב").doesNotContain("{");
        }

        @Test
        @DisplayName("a blank template falls back to the default")
        void blankTemplateFallsBack() {
            String text = sentTextFor(evening(10L, "ערב היכרות", null), "   ", "נועה", null);

            assertThat(text).contains("נועה").doesNotContain("{");
        }

        @Test
        @DisplayName("a template of her own has every placeholder filled in")
        void customTemplate() {
            Event event = evening(10L, "ערב היכרות", "ירושלים");
            String text = sentTextFor(event, "{שם}, מוזמנת ל{מפגש} ב־{תאריך}{מיקום}", "נועה", "כהן");

            assertThat(text)
                    .contains("נועה כהן")
                    .contains("ערב היכרות")
                    .contains("2027-01-20T20:00")
                    .contains("בירושלים")
                    .doesNotContain("{");
        }

        @Test
        @DisplayName("an evening with no place named says nothing about where")
        void noLocation() {
            String text = sentTextFor(evening(10L, "ערב היכרות", "  "), "{שם}{מיקום}", "נועה", null);

            assertThat(text).isEqualTo("נועה");
        }

        @Test
        @DisplayName("an evening with no title or date leaves those gaps empty")
        void missingTitleAndDate() {
            Event event = evening(10L, null, null);
            event.setStartsAt(null);

            String text = sentTextFor(event, "[{מפגש}][{תאריך}]", "נועה", null);

            assertThat(text).isEqualTo("[][]");
        }
    }

    @Nested
    @DisplayName("the scheduled sweep")
    class Sweep {

        @Test
        @DisplayName("does nothing at all when no provider is set up")
        void skipsWithoutProvider() {
            when(smsGateway.isConfigured()).thenReturn(false);

            service.sendDueInvitations();

            verify(eventRepository, never()).findDueForInvites(any());
        }

        @Test
        @DisplayName("sends for each evening that has come due and stamps it")
        void sendsForDueEvenings() {
            Event first = evening(10L, "ערב ראשון", null);
            Event second = evening(20L, "ערב שני", null);
            configured();
            when(eventRepository.findDueForInvites(any())).thenReturn(List.of(first, second));
            when(invitationRepository.findByEventIdOrderByInvitedAtAsc(10L))
                    .thenReturn(List.of(guest(1L, "נועה", "0501111111", true)));
            when(invitationRepository.findByEventIdOrderByInvitedAtAsc(20L))
                    .thenReturn(List.of(guest(2L, "דנה", "0502222222", true)));

            service.sendDueInvitations();

            assertThat(first.getInvitesSentAt()).isNotNull();
            assertThat(second.getInvitesSentAt()).isNotNull();
            verify(smsGateway).send(eq("0501111111"), anyString(), anyString());
            verify(smsGateway).send(eq("0502222222"), anyString(), anyString());
        }

        @Test
        @DisplayName("an evening that blows up does not take the next one with it")
        void oneBadEveningDoesNotStopTheSweep() {
            Event broken = evening(10L, "ערב שבור", null);
            Event fine = evening(20L, "ערב תקין", null);
            configured();
            when(eventRepository.findDueForInvites(any())).thenReturn(List.of(broken, fine));
            when(invitationRepository.findByEventIdOrderByInvitedAtAsc(10L))
                    .thenThrow(new IllegalStateException("database went away"));
            when(invitationRepository.findByEventIdOrderByInvitedAtAsc(20L))
                    .thenReturn(List.of(guest(2L, "דנה", "0502222222", true)));

            service.sendDueInvitations();

            assertThat(broken.getInvitesSentAt()).isNull();
            assertThat(fine.getInvitesSentAt()).isNotNull();
            verify(eventRepository).save(fine);
            verify(eventRepository, never()).save(broken);
        }

        @Test
        @DisplayName("nothing due means nothing sent")
        void nothingDue() {
            configured();
            when(eventRepository.findDueForInvites(any())).thenReturn(List.of());

            service.sendDueInvitations();

            verify(smsGateway, never()).send(anyString(), anyString(), anyString());
        }
    }
}
