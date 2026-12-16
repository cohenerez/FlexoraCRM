package com.flexora.backend.service.serviceImpl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.web.server.ResponseStatusException;

import com.flexora.backend.dto.EventDTO;
import com.flexora.backend.mapper.EventMapper;
import com.flexora.backend.model.Event;
import com.flexora.backend.model.EventStatus;
import com.flexora.backend.model.InvitationStatus;
import com.flexora.backend.repository.EventRepository;
import com.flexora.backend.repository.InvitationRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EventServiceImplTest {

    @Mock private EventRepository eventRepository;
    @Mock private InvitationRepository invitationRepository;
    @Mock private EventMapper eventMapper;

    @InjectMocks private EventServiceImpl service;

    @BeforeEach
    void stubMapper() {
        when(eventMapper.toDto(any(Event.class))).thenAnswer(call -> {
            Event source = call.getArgument(0);
            EventDTO dto = new EventDTO();
            dto.setId(source.getId());
            dto.setTitle(source.getTitle());
            return dto;
        });
    }

    private static Event evening(Long id, String title) {
        Event event = new Event();
        event.setId(id);
        event.setTitle(title);
        event.setStartsAt(LocalDateTime.now().plusWeeks(2));
        return event;
    }

    @Nested
    @DisplayName("creating an evening")
    class Saving {

        @Test
        @DisplayName("a new evening starts as a draft")
        void defaultsToDraft() {
            Event event = evening(null, "ערב היכרות");
            event.setStatus(null);
            when(eventRepository.save(any(Event.class))).thenAnswer(c -> c.getArgument(0));

            assertThat(service.save(event).getStatus()).isEqualTo(EventStatus.DRAFT);
        }

        @Test
        @DisplayName("a status that was chosen is kept")
        void keepsChosenStatus() {
            Event event = evening(null, "ערב היכרות");
            event.setStatus(EventStatus.OPEN);
            when(eventRepository.save(any(Event.class))).thenAnswer(c -> c.getArgument(0));

            assertThat(service.save(event).getStatus()).isEqualTo(EventStatus.OPEN);
        }

        @Test
        @DisplayName("refuses an evening with no title")
        void requiresTitle() {
            Event noTitle = evening(null, null);
            assertThatThrownBy(() -> service.save(noTitle))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("title");

            Event blankTitle = evening(null, "   ");
            assertThatThrownBy(() -> service.save(blankTitle))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("title");

            verify(eventRepository, never()).save(any());
        }

        @Test
        @DisplayName("refuses an evening with no date")
        void requiresStartsAt() {
            Event event = evening(null, "ערב היכרות");
            event.setStartsAt(null);

            assertThatThrownBy(() -> service.save(event))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("startsAt");

            verify(eventRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("updating an evening")
    class Updating {

        @Test
        @DisplayName("applies only the fields that arrived")
        void appliesOnlyWhatArrived() {
            Event existing = evening(1L, "ערב היכרות");
            existing.setLocation("תל אביב");
            existing.setCapacity(40);
            when(eventRepository.findById(1L)).thenReturn(Optional.of(existing));
            when(eventRepository.save(any(Event.class))).thenAnswer(c -> c.getArgument(0));

            Event changes = new Event();
            changes.setCapacity(50);
            changes.setPrice(new BigDecimal("120.00"));

            Event updated = service.update(1L, changes).orElseThrow();

            assertThat(updated.getCapacity()).isEqualTo(50);
            assertThat(updated.getPrice()).isEqualByComparingTo("120.00");
            assertThat(updated.getLocation()).isEqualTo("תל אביב");
            assertThat(updated.getTitle()).isEqualTo("ערב היכרות");
        }

        @Test
        @DisplayName("says nothing was found rather than inventing an evening")
        void missingEvent() {
            when(eventRepository.findById(99L)).thenReturn(Optional.empty());

            assertThat(service.update(99L, new Event())).isEmpty();
            verify(eventRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("deleting an evening")
    class Deleting {

        @Test
        void deletesExisting() {
            when(eventRepository.existsById(1L)).thenReturn(true);

            assertThat(service.delete(1L)).isTrue();
            verify(eventRepository).deleteById(1L);
        }

        @Test
        void missingIsFalse() {
            when(eventRepository.existsById(99L)).thenReturn(false);

            assertThat(service.delete(99L)).isFalse();
            verify(eventRepository, never()).deleteById(anyLong());
        }
    }

    @Nested
    @DisplayName("seats and counts")
    class Counts {

        @Test
        @DisplayName("seats left is the capacity less those who confirmed")
        void seatsLeft() {
            Event event = evening(1L, "ערב היכרות");
            event.setCapacity(40);
            when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
            when(invitationRepository.countByEventIdAndStatus(1L, InvitationStatus.CONFIRMED)).thenReturn(12L);
            when(invitationRepository.countByEventIdAndStatus(1L, InvitationStatus.ATTENDED)).thenReturn(9L);

            EventDTO dto = service.getWithCounts(1L).orElseThrow();

            assertThat(dto.getConfirmedCount()).isEqualTo(12L);
            assertThat(dto.getAttendedCount()).isEqualTo(9L);
            assertThat(dto.getSeatsLeft()).isEqualTo(28L);
        }

        @Test
        @DisplayName("no capacity set means no seat count, not an unlimited one")
        void noCapacityMeansNoSeatCount() {
            Event event = evening(1L, "ערב היכרות");
            event.setCapacity(null);
            when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
            when(invitationRepository.countByEventIdAndStatus(anyLong(), any())).thenReturn(5L);

            assertThat(service.getWithCounts(1L).orElseThrow().getSeatsLeft()).isNull();
        }

        @Test
        @DisplayName("a full evening shows no seats left")
        void fullEvening() {
            Event event = evening(1L, "ערב היכרות");
            event.setCapacity(20);
            when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
            when(invitationRepository.countByEventIdAndStatus(1L, InvitationStatus.CONFIRMED)).thenReturn(20L);
            when(invitationRepository.countByEventIdAndStatus(1L, InvitationStatus.ATTENDED)).thenReturn(0L);

            assertThat(service.getWithCounts(1L).orElseThrow().getSeatsLeft()).isZero();
        }

        @Test
        @DisplayName("an over-booked evening reports a negative, rather than hiding it")
        void overBooked() {
            Event event = evening(1L, "ערב היכרות");
            event.setCapacity(10);
            when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
            when(invitationRepository.countByEventIdAndStatus(1L, InvitationStatus.CONFIRMED)).thenReturn(12L);
            when(invitationRepository.countByEventIdAndStatus(1L, InvitationStatus.ATTENDED)).thenReturn(0L);

            assertThat(service.getWithCounts(1L).orElseThrow().getSeatsLeft()).isEqualTo(-2L);
        }

        @Test
        @DisplayName("counts are attached to every evening in the list")
        void countsForTheWholeList() {
            Event first = evening(1L, "ערב ראשון");
            first.setCapacity(30);
            Event second = evening(2L, "ערב שני");
            second.setCapacity(null);
            when(eventRepository.findAllByOrderByStartsAtDesc()).thenReturn(List.of(first, second));
            when(invitationRepository.countByEventIdAndStatus(1L, InvitationStatus.CONFIRMED)).thenReturn(4L);
            when(invitationRepository.countByEventIdAndStatus(1L, InvitationStatus.ATTENDED)).thenReturn(2L);
            when(invitationRepository.countByEventIdAndStatus(2L, InvitationStatus.CONFIRMED)).thenReturn(7L);
            when(invitationRepository.countByEventIdAndStatus(2L, InvitationStatus.ATTENDED)).thenReturn(0L);

            assertThat(service.findAllWithCounts())
                    .extracting(EventDTO::getId, EventDTO::getConfirmedCount, EventDTO::getSeatsLeft)
                    .containsExactly(
                            org.assertj.core.groups.Tuple.tuple(1L, 4L, 26L),
                            org.assertj.core.groups.Tuple.tuple(2L, 7L, null));
        }

        @Test
        @DisplayName("an evening that is not there has no counts either")
        void missingEventHasNoCounts() {
            when(eventRepository.findById(99L)).thenReturn(Optional.empty());

            assertThat(service.getWithCounts(99L)).isEmpty();
            verify(invitationRepository, never()).countByEventIdAndStatus(anyLong(), any());
        }
    }

    @Test
    @DisplayName("the list comes back newest first, as the repository orders it")
    void listIsOrderedByTheRepository() {
        Event first = evening(1L, "ערב ראשון");
        Event second = evening(2L, "ערב שני");
        when(eventRepository.findAllByOrderByStartsAtDesc()).thenReturn(List.of(second, first));

        assertThat(service.findAll()).extracting(Event::getId).containsExactly(2L, 1L);
    }
}
