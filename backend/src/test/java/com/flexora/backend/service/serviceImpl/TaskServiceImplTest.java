package com.flexora.backend.service.serviceImpl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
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

import com.flexora.backend.dto.TaskDTO;
import com.flexora.backend.dto.TaskRequest;
import com.flexora.backend.mapper.TaskMapper;
import com.flexora.backend.model.Event;
import com.flexora.backend.model.Pairing;
import com.flexora.backend.model.Participant;
import com.flexora.backend.model.Task;
import com.flexora.backend.model.TaskPriority;
import com.flexora.backend.model.TaskStatus;
import com.flexora.backend.repository.EventRepository;
import com.flexora.backend.repository.PairingRepository;
import com.flexora.backend.repository.ParticipantRepository;
import com.flexora.backend.repository.TaskRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TaskServiceImplTest {

    @Mock private TaskRepository taskRepository;
    @Mock private ParticipantRepository participantRepository;
    @Mock private EventRepository eventRepository;
    @Mock private PairingRepository pairingRepository;
    @Mock private TaskMapper taskMapper;

    @InjectMocks private TaskServiceImpl service;

    @BeforeEach
    void stubMapper() {
        when(taskMapper.toDto(any(Task.class))).thenAnswer(call -> {
            Task source = call.getArgument(0);
            TaskDTO dto = new TaskDTO();
            dto.setId(source.getId());
            dto.setTitle(source.getTitle());
            dto.setNotes(source.getNotes());
            dto.setStatus(source.getStatus());
            dto.setPriority(source.getPriority());
            dto.setDueOn(source.getDueOn());
            dto.setOverdue(source.isOverdue());
            dto.setCompletedAt(source.getCompletedAt());
            if (source.getParticipant() != null) {
                dto.setParticipantId(source.getParticipant().getId());
            }
            if (source.getEvent() != null) {
                dto.setEventId(source.getEvent().getId());
            }
            if (source.getPairing() != null) {
                dto.setPairingId(source.getPairing().getId());
            }
            return dto;
        });
        when(taskRepository.save(any(Task.class))).thenAnswer(c -> c.getArgument(0));
    }

    private static TaskRequest titled(String title) {
        TaskRequest request = new TaskRequest();
        request.setTitle(title);
        return request;
    }

    private static Task task(Long id, String title, TaskStatus status, TaskPriority priority, LocalDate dueOn) {
        Task task = new Task();
        task.setId(id);
        task.setTitle(title);
        task.setStatus(status);
        task.setPriority(priority);
        task.setDueOn(dueOn);
        return task;
    }

    @Nested
    @DisplayName("creating a task")
    class Creating {

        @Test
        @DisplayName("a new task is open, of normal priority, and keeps its title tidy")
        void defaults() {
            TaskDTO dto = service.create(titled("  להתקשר לנועה  "));

            assertThat(dto.getTitle()).isEqualTo("להתקשר לנועה");
            assertThat(dto.getStatus()).isEqualTo(TaskStatus.OPEN);
            assertThat(dto.getPriority()).isEqualTo(TaskPriority.NORMAL);
            assertThat(dto.getCompletedAt()).isNull();
        }

        @Test
        @DisplayName("refuses a task with nothing to do")
        void requiresTitle() {
            assertThatThrownBy(() -> service.create(null))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("needs a title");
            assertThatThrownBy(() -> service.create(titled(null)))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("needs a title");
            assertThatThrownBy(() -> service.create(titled("   ")))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("needs a title");

            verify(taskRepository, never()).save(any());
        }

        @Test
        @DisplayName("empty notes are stored as nothing, not as an empty string")
        void blankNotesBecomeNull() {
            TaskRequest request = titled("להתקשר");
            request.setNotes("   ");

            assertThat(service.create(request).getNotes()).isNull();
        }

        @Test
        @DisplayName("a task created as done is stamped as done now")
        void createdDoneIsStamped() {
            TaskRequest request = titled("נשלחו פרטים");
            request.setStatus(TaskStatus.DONE);

            TaskDTO dto = service.create(request);

            assertThat(dto.getStatus()).isEqualTo(TaskStatus.DONE);
            assertThat(dto.getCompletedAt()).isNotNull();
        }

        @Test
        @DisplayName("a task can hang off a person, an evening and a match at once")
        void linksToAllThree() {
            Participant participant = new Participant();
            participant.setId(1L);
            Event event = new Event();
            event.setId(10L);
            Pairing pairing = new Pairing();
            pairing.setId(5L);
            when(participantRepository.findById(1L)).thenReturn(Optional.of(participant));
            when(eventRepository.findById(10L)).thenReturn(Optional.of(event));
            when(pairingRepository.findById(5L)).thenReturn(Optional.of(pairing));

            TaskRequest request = titled("לסכם את הערב");
            request.setParticipantId(1L);
            request.setEventId(10L);
            request.setPairingId(5L);

            TaskDTO dto = service.create(request);

            assertThat(dto.getParticipantId()).isEqualTo(1L);
            assertThat(dto.getEventId()).isEqualTo(10L);
            assertThat(dto.getPairingId()).isEqualTo(5L);
        }

        @Test
        @DisplayName("a plain reminder needs no subject at all")
        void needsNoSubject() {
            TaskDTO dto = service.create(titled("להזמין כיבוד"));

            assertThat(dto.getParticipantId()).isNull();
            assertThat(dto.getEventId()).isNull();
            assertThat(dto.getPairingId()).isNull();
            verify(participantRepository, never()).findById(anyLong());
        }

        @Test
        @DisplayName("refuses a link to something that does not exist")
        void refusesMissingLinks() {
            when(participantRepository.findById(99L)).thenReturn(Optional.empty());
            TaskRequest noPerson = titled("להתקשר");
            noPerson.setParticipantId(99L);
            assertThatThrownBy(() -> service.create(noPerson))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("Participant not found");

            when(eventRepository.findById(99L)).thenReturn(Optional.empty());
            TaskRequest noEvent = titled("להתקשר");
            noEvent.setEventId(99L);
            assertThatThrownBy(() -> service.create(noEvent))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("Event not found");

            when(pairingRepository.findById(99L)).thenReturn(Optional.empty());
            TaskRequest noPairing = titled("להתקשר");
            noPairing.setPairingId(99L);
            assertThatThrownBy(() -> service.create(noPairing))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("Pairing not found");
        }

        @Test
        @DisplayName("a zero id means no link, and is not looked up")
        void zeroClearsTheLink() {
            TaskRequest request = titled("להתקשר");
            request.setParticipantId(0L);
            request.setEventId(0L);
            request.setPairingId(0L);

            TaskDTO dto = service.create(request);

            assertThat(dto.getParticipantId()).isNull();
            verify(participantRepository, never()).findById(anyLong());
            verify(eventRepository, never()).findById(anyLong());
            verify(pairingRepository, never()).findById(anyLong());
        }
    }

    @Nested
    @DisplayName("updating a task")
    class Updating {

        @Test
        @DisplayName("applies only the fields that arrived")
        void appliesOnlyWhatArrived() {
            Task existing = task(1L, "להתקשר לנועה", TaskStatus.OPEN, TaskPriority.NORMAL, null);
            existing.setNotes("אחרי שבע בערב");
            when(taskRepository.findById(1L)).thenReturn(Optional.of(existing));

            TaskRequest request = new TaskRequest();
            request.setPriority(TaskPriority.HIGH);

            TaskDTO dto = service.update(1L, request);

            assertThat(dto.getPriority()).isEqualTo(TaskPriority.HIGH);
            assertThat(dto.getTitle()).isEqualTo("להתקשר לנועה");
            assertThat(dto.getNotes()).isEqualTo("אחרי שבע בערב");
        }

        @Test
        @DisplayName("a blank title is ignored rather than wiping the old one")
        void blankTitleIsIgnored() {
            Task existing = task(1L, "להתקשר לנועה", TaskStatus.OPEN, TaskPriority.NORMAL, null);
            when(taskRepository.findById(1L)).thenReturn(Optional.of(existing));

            assertThat(service.update(1L, titled("   ")).getTitle()).isEqualTo("להתקשר לנועה");
        }

        @Test
        @DisplayName("an empty request leaves the task exactly as it was")
        void emptyRequestChangesNothing() {
            Task existing = task(1L, "להתקשר לנועה", TaskStatus.OPEN, TaskPriority.NORMAL, null);
            when(taskRepository.findById(1L)).thenReturn(Optional.of(existing));

            assertThat(service.update(1L, null).getTitle()).isEqualTo("להתקשר לנועה");
            verify(taskRepository, never()).save(any());
        }

        @Test
        @DisplayName("marking a task done stamps when it was finished")
        void markingDoneStamps() {
            Task existing = task(1L, "להתקשר", TaskStatus.OPEN, TaskPriority.NORMAL, null);
            when(taskRepository.findById(1L)).thenReturn(Optional.of(existing));

            TaskRequest request = new TaskRequest();
            request.setStatus(TaskStatus.DONE);

            assertThat(service.update(1L, request).getCompletedAt()).isNotNull();
        }

        @Test
        @DisplayName("reopening a task clears when it was finished")
        void reopeningClearsTheStamp() {
            Task existing = task(1L, "להתקשר", TaskStatus.DONE, TaskPriority.NORMAL, null);
            existing.setCompletedAt(LocalDateTime.now().minusDays(2));
            when(taskRepository.findById(1L)).thenReturn(Optional.of(existing));

            TaskRequest request = new TaskRequest();
            request.setStatus(TaskStatus.OPEN);

            assertThat(service.update(1L, request).getCompletedAt()).isNull();
        }

        @Test
        @DisplayName("refuses a task that does not exist")
        void refusesMissingTask() {
            when(taskRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.update(99L, titled("משהו")))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("Task not found");
        }
    }

    @Nested
    @DisplayName("ticking a task off")
    class Toggling {

        @Test
        @DisplayName("an open task becomes done and is stamped")
        void openBecomesDone() {
            Task existing = task(1L, "להתקשר", TaskStatus.OPEN, TaskPriority.NORMAL, null);
            when(taskRepository.findById(1L)).thenReturn(Optional.of(existing));

            TaskDTO dto = service.toggle(1L);

            assertThat(dto.getStatus()).isEqualTo(TaskStatus.DONE);
            assertThat(dto.getCompletedAt()).isNotNull();
        }

        @Test
        @DisplayName("a done task becomes open again and loses its stamp")
        void doneBecomesOpen() {
            Task existing = task(1L, "להתקשר", TaskStatus.DONE, TaskPriority.NORMAL, null);
            existing.setCompletedAt(LocalDateTime.now().minusHours(3));
            when(taskRepository.findById(1L)).thenReturn(Optional.of(existing));

            TaskDTO dto = service.toggle(1L);

            assertThat(dto.getStatus()).isEqualTo(TaskStatus.OPEN);
            assertThat(dto.getCompletedAt()).isNull();
        }

        @Test
        @DisplayName("refuses a task that does not exist")
        void refusesMissingTask() {
            when(taskRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.toggle(99L))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("Task not found");
        }
    }

    @Nested
    @DisplayName("the working order of the list")
    class Ordering {

        @Test
        @DisplayName("soonest first, then by priority, with undated tasks last")
        void workingOrder() {
            LocalDate today = LocalDate.now();
            Task undated = task(1L, "מתישהו", TaskStatus.OPEN, TaskPriority.HIGH, null);
            Task dueToday = task(2L, "היום", TaskStatus.OPEN, TaskPriority.LOW, today);
            Task overdue = task(3L, "אתמול", TaskStatus.OPEN, TaskPriority.NORMAL, today.minusDays(1));
            Task dueTodayUrgent = task(4L, "היום, דחוף", TaskStatus.OPEN, TaskPriority.HIGH, today);
            when(taskRepository.findAll()).thenReturn(List.of(undated, dueToday, overdue, dueTodayUrgent));

            assertThat(service.find(null))
                    .extracting(TaskDTO::getId)
                    .containsExactly(3L, 4L, 2L, 1L);
        }

        @Test
        @DisplayName("two tasks on the same day and priority come newest first")
        void newestFirstWithinADay() {
            LocalDate today = LocalDate.now();
            Task older = task(1L, "ראשון", TaskStatus.OPEN, TaskPriority.NORMAL, today);
            older.setCreatedAt(LocalDateTime.now().minusDays(2));
            Task newer = task(2L, "שני", TaskStatus.OPEN, TaskPriority.NORMAL, today);
            newer.setCreatedAt(LocalDateTime.now().minusHours(1));
            when(taskRepository.findAll()).thenReturn(List.of(older, newer));

            assertThat(service.find(null)).extracting(TaskDTO::getId).containsExactly(2L, 1L);
        }

        @Test
        @DisplayName("a status narrows the list without changing the order")
        void filteringByStatus() {
            LocalDate today = LocalDate.now();
            when(taskRepository.findByStatus(TaskStatus.OPEN)).thenReturn(List.of(
                    task(1L, "מאוחר", TaskStatus.OPEN, TaskPriority.LOW, today.plusDays(3)),
                    task(2L, "מוקדם", TaskStatus.OPEN, TaskPriority.LOW, today)));

            assertThat(service.find(TaskStatus.OPEN)).extracting(TaskDTO::getId).containsExactly(2L, 1L);
            verify(taskRepository, never()).findAll();
        }

        @Test
        @DisplayName("the same order applies to a person's, an evening's and a match's tasks")
        void sameOrderEverywhere() {
            LocalDate today = LocalDate.now();
            List<Task> twoTasks = List.of(
                    task(1L, "מאוחר", TaskStatus.OPEN, TaskPriority.NORMAL, today.plusDays(2)),
                    task(2L, "היום", TaskStatus.OPEN, TaskPriority.NORMAL, today));
            when(taskRepository.findByParticipantId(1L)).thenReturn(twoTasks);
            when(taskRepository.findByEventId(10L)).thenReturn(twoTasks);
            when(taskRepository.findByPairingId(5L)).thenReturn(twoTasks);

            assertThat(service.findByParticipant(1L)).extracting(TaskDTO::getId).containsExactly(2L, 1L);
            assertThat(service.findByEvent(10L)).extracting(TaskDTO::getId).containsExactly(2L, 1L);
            assertThat(service.findByPairing(5L)).extracting(TaskDTO::getId).containsExactly(2L, 1L);
        }
    }

    @Nested
    @DisplayName("the summary on the dashboard")
    class Summary {

        @Test
        @DisplayName("counts what is open and what is late")
        void counts() {
            when(taskRepository.countByStatus(TaskStatus.OPEN)).thenReturn(7L);
            when(taskRepository.countOverdue(org.mockito.ArgumentMatchers.eq(TaskStatus.OPEN), any()))
                    .thenReturn(2L);

            Map<String, Long> summary = service.summary();

            assertThat(summary).containsExactly(
                    org.assertj.core.api.Assertions.entry("open", 7L),
                    org.assertj.core.api.Assertions.entry("overdue", 2L));
        }

        @Test
        @DisplayName("the overdue count is asked for as of today")
        void overdueIsAsOfToday() {
            when(taskRepository.countByStatus(TaskStatus.OPEN)).thenReturn(0L);
            when(taskRepository.countOverdue(any(), any())).thenReturn(0L);

            service.summary();

            org.mockito.ArgumentCaptor<LocalDate> asOf = org.mockito.ArgumentCaptor.forClass(LocalDate.class);
            verify(taskRepository).countOverdue(org.mockito.ArgumentMatchers.eq(TaskStatus.OPEN), asOf.capture());
            assertThat(asOf.getValue()).isEqualTo(LocalDate.now());
        }
    }

    @Nested
    @DisplayName("deleting a task")
    class Deleting {

        @Test
        void deletesExisting() {
            when(taskRepository.existsById(1L)).thenReturn(true);

            assertThat(service.delete(1L)).isTrue();
            verify(taskRepository).deleteById(1L);
        }

        @Test
        void missingIsFalse() {
            when(taskRepository.existsById(99L)).thenReturn(false);

            assertThat(service.delete(99L)).isFalse();
            verify(taskRepository, never()).deleteById(anyLong());
        }
    }
}
