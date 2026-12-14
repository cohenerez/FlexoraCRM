package com.flexora.backend.service.serviceImpl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.flexora.backend.dto.IntakeLead;
import com.flexora.backend.dto.IntakeSubmissionDTO;
import com.flexora.backend.dto.ParticipantDTO;
import com.flexora.backend.integration.sms.IsraeliPhone;
import com.flexora.backend.mapper.IntakeSubmissionMapper;
import com.flexora.backend.model.IntakeStatus;
import com.flexora.backend.model.IntakeSubmission;
import com.flexora.backend.model.Participant;
import com.flexora.backend.model.ParticipantStatus;
import com.flexora.backend.repository.IntakeSubmissionRepository;
import com.flexora.backend.repository.ParticipantRepository;
import com.flexora.backend.service.IntakeService;

/**
 * What happens to a lead between arriving and becoming a person.
 *
 * The rule throughout: a lead may fill a gap, but it may never overwrite
 * something Efrat already knows. Two sources disagreeing about a surname is a
 * question for her, not a race between writes - and a wrong merge of two
 * people cannot be undone once their histories are joined.
 */
@Service
public class IntakeServiceImpl implements IntakeService {

    private static final Logger log = LoggerFactory.getLogger(IntakeServiceImpl.class);

    private final IntakeSubmissionRepository submissions;
    private final ParticipantRepository participants;
    private final IntakeSubmissionMapper mapper;

    public IntakeServiceImpl(IntakeSubmissionRepository submissions,
                             ParticipantRepository participants,
                             IntakeSubmissionMapper mapper) {
        this.submissions = submissions;
        this.participants = participants;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public IntakeSubmissionDTO submit(IntakeLead lead) {
        // Meta redelivers a webhook it thinks was not acknowledged, and a form
        // can fire twice on a flaky connection. The same id is the same lead.
        if (lead.externalId() != null && !lead.externalId().isBlank()) {
            Optional<IntakeSubmission> seen =
                    submissions.findBySourceAndExternalId(lead.source(), lead.externalId());
            if (seen.isPresent()) {
                log.debug("Intake {} from {} already seen", lead.externalId(), lead.source());
                return enrich(seen.get());
            }
        }

        IntakeSubmission row = new IntakeSubmission();
        row.setSource(lead.source());
        row.setExternalId(blankToNull(lead.externalId()));
        row.setFirstName(trim(lead.firstName()));
        row.setLastName(trim(lead.lastName()));
        row.setPhoneRaw(trim(lead.phone()));
        row.setPhone(IsraeliPhone.normalize(lead.phone()));
        row.setEmail(normalizeEmail(lead.email()));
        row.setGender(lead.gender());
        row.setBirthDate(lead.birthDate());
        row.setCity(trim(lead.city()));
        row.setMarketingConsent(Boolean.TRUE.equals(lead.marketingConsent()));
        row.setRawPayload(lead.rawPayload());

        decide(row);
        return enrich(submissions.save(row));
    }

    /** Everything that can be settled without asking Efrat. */
    private void decide(IntakeSubmission row) {
        if (row.getPhone() == null) {
            review(row, "מספר הטלפון אינו תקין ולא ניתן לזהות לפיו");
            return;
        }

        Optional<Participant> byPhone = participants.findByPhone(row.getPhone());
        if (byPhone.isPresent()) {
            applyToExisting(row, byPhone.get());
            return;
        }

        // No phone match. An email that belongs to someone else is the
        // dangerous case: a new number for a known person, or a shared family
        // address. Guessing either way joins or splits two people wrongly.
        if (row.getEmail() != null) {
            Optional<Participant> byEmail = participants.findFirstByEmailIgnoreCase(row.getEmail());
            if (byEmail.isPresent()) {
                review(row, "המייל רשום כבר אצל " + name(byEmail.get())
                        + " עם מספר טלפון אחר");
                return;
            }
        }

        List<String> missing = new ArrayList<>();
        if (isBlank(row.getFirstName())) {
            missing.add("שם פרטי");
        }
        if (row.getGender() == null) {
            missing.add("מגדר");
        }
        if (!missing.isEmpty()) {
            review(row, "חסר " + String.join(" ו", missing));
            return;
        }

        Participant created = new Participant();
        created.setFirstName(row.getFirstName());
        created.setLastName(row.getLastName());
        created.setPhone(row.getPhone());
        created.setEmail(row.getEmail());
        created.setGender(row.getGender());
        created.setBirthDate(row.getBirthDate());
        created.setCity(row.getCity());
        created.setStatus(ParticipantStatus.LEAD);
        created.setSource(row.getSource());
        created.setMarketingConsent(row.isMarketingConsent());

        Participant saved = participants.save(created);
        row.setStatus(IntakeStatus.CREATED);
        row.setParticipantId(saved.getId());
        row.setResolvedAt(LocalDateTime.now());
    }

    /**
     * A known phone. Empty fields are filled in; fields that disagree are not
     * touched and become a question.
     */
    private void applyToExisting(IntakeSubmission row, Participant person) {
        List<String> clashes = new ArrayList<>();
        clash(clashes, "שם פרטי", person.getFirstName(), row.getFirstName());
        clash(clashes, "שם משפחה", person.getLastName(), row.getLastName());
        clash(clashes, "מייל", person.getEmail(), row.getEmail());
        clash(clashes, "עיר", person.getCity(), row.getCity());
        if (person.getGender() != null && row.getGender() != null
                && person.getGender() != row.getGender()) {
            clashes.add("מגדר");
        }
        if (person.getBirthDate() != null && row.getBirthDate() != null
                && !person.getBirthDate().equals(row.getBirthDate())) {
            clashes.add("תאריך לידה");
        }

        if (!clashes.isEmpty()) {
            row.setParticipantId(person.getId());
            review(row, "סתירה מול " + name(person) + ": " + String.join(", ", clashes));
            return;
        }

        fillGaps(person, row);
        participants.save(person);

        row.setStatus(IntakeStatus.MATCHED);
        row.setParticipantId(person.getId());
        row.setResolvedAt(LocalDateTime.now());
    }

    private void fillGaps(Participant person, IntakeSubmission row) {
        if (isBlank(person.getFirstName())) {
            person.setFirstName(row.getFirstName());
        }
        if (isBlank(person.getLastName())) {
            person.setLastName(row.getLastName());
        }
        if (isBlank(person.getEmail())) {
            person.setEmail(row.getEmail());
        }
        if (isBlank(person.getCity())) {
            person.setCity(row.getCity());
        }
        if (person.getGender() == null) {
            person.setGender(row.getGender());
        }
        if (person.getBirthDate() == null) {
            person.setBirthDate(row.getBirthDate());
        }
        // Consent is only ever granted here, never taken away: a form is how
        // someone agrees, and it is not how they withdraw.
        if (row.isMarketingConsent()) {
            person.setMarketingConsent(true);
        }
    }

    private static void clash(List<String> into, String label, String stored, String incoming) {
        if (!isBlank(stored) && !isBlank(incoming)
                && !stored.trim().equalsIgnoreCase(incoming.trim())) {
            into.add(label);
        }
    }

    private static void review(IntakeSubmission row, String reason) {
        row.setStatus(IntakeStatus.NEEDS_REVIEW);
        row.setReason(reason);
    }

    @Override
    @Transactional(readOnly = true)
    public List<IntakeSubmissionDTO> list(IntakeStatus status) {
        List<IntakeSubmission> rows = status == null
                ? submissions.findTop200ByOrderByReceivedAtDesc()
                : submissions.findByStatusOrderByReceivedAtDesc(status);
        return rows.stream().map(this::enrich).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long pendingCount() {
        return submissions.countByStatus(IntakeStatus.NEEDS_REVIEW);
    }

    @Override
    @Transactional
    public IntakeSubmissionDTO createParticipant(Long submissionId, ParticipantDTO overrides) {
        IntakeSubmission row = load(submissionId);
        requirePending(row);

        ParticipantDTO dto = overrides == null ? new ParticipantDTO() : overrides;
        Participant person = new Participant();
        person.setFirstName(firstNonBlank(dto.getFirstName(), row.getFirstName()));
        person.setLastName(firstNonBlank(dto.getLastName(), row.getLastName()));
        person.setPhone(firstNonBlank(dto.getPhone(), row.getPhone()));
        person.setEmail(firstNonBlank(dto.getEmail(), row.getEmail()));
        person.setGender(dto.getGender() != null ? dto.getGender() : row.getGender());
        person.setBirthDate(dto.getBirthDate() != null ? dto.getBirthDate() : row.getBirthDate());
        person.setCity(firstNonBlank(dto.getCity(), row.getCity()));
        person.setStatus(dto.getStatus() != null ? dto.getStatus() : ParticipantStatus.LEAD);
        person.setSource(row.getSource());
        person.setMarketingConsent(dto.isMarketingConsent() || row.isMarketingConsent());

        if (isBlank(person.getFirstName()) || person.getGender() == null
                || isBlank(person.getPhone())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "שם פרטי, מגדר וטלפון הם שדות חובה");
        }
        if (participants.existsByPhone(person.getPhone())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "מספר הטלפון כבר קיים במאגר");
        }

        Participant saved = participants.save(person);
        row.setStatus(IntakeStatus.CREATED);
        row.setParticipantId(saved.getId());
        row.setResolvedAt(LocalDateTime.now());
        return enrich(submissions.save(row));
    }

    @Override
    @Transactional
    public IntakeSubmissionDTO applyToParticipant(Long submissionId, Long participantId) {
        IntakeSubmission row = load(submissionId);
        requirePending(row);
        Participant person = participants.findById(participantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "משתתף לא נמצא"));

        // Efrat decided this is the same person, so the lead's values win where
        // she has none. Where she has a value, hers stands - she saw both.
        fillGaps(person, row);
        participants.save(person);

        row.setStatus(IntakeStatus.MATCHED);
        row.setParticipantId(person.getId());
        row.setResolvedAt(LocalDateTime.now());
        return enrich(submissions.save(row));
    }

    @Override
    @Transactional
    public IntakeSubmissionDTO dismiss(Long submissionId) {
        IntakeSubmission row = load(submissionId);
        requirePending(row);
        row.setStatus(IntakeStatus.DISMISSED);
        row.setResolvedAt(LocalDateTime.now());
        return enrich(submissions.save(row));
    }

    private IntakeSubmission load(Long id) {
        return submissions.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "הגשה לא נמצאה"));
    }

    private static void requirePending(IntakeSubmission row) {
        if (row.getStatus() != IntakeStatus.NEEDS_REVIEW) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "ההגשה כבר טופלה");
        }
    }

    /** Adds the person the row points at, so the screen can show both sides. */
    private IntakeSubmissionDTO enrich(IntakeSubmission row) {
        IntakeSubmissionDTO dto = mapper.toDto(row);
        Long id = row.getParticipantId();
        if (id == null && row.getPhone() != null) {
            id = participants.findByPhone(row.getPhone()).map(Participant::getId).orElse(null);
        }
        if (id != null) {
            participants.findById(id).ifPresent(person -> {
                dto.setMatchedParticipantId(person.getId());
                dto.setMatchedParticipantName(name(person));
                dto.setMatchedParticipantPhone(person.getPhone());
                dto.setMatchedParticipantEmail(person.getEmail());
                dto.setMatchedParticipantCity(person.getCity());
            });
        }
        return dto;
    }

    private static String name(Participant p) {
        return isBlank(p.getLastName())
                ? String.valueOf(p.getFirstName())
                : p.getFirstName() + " " + p.getLastName();
    }

    private static String normalizeEmail(String email) {
        String t = trim(email);
        return t == null ? null : t.toLowerCase(Locale.ROOT);
    }

    private static String firstNonBlank(String a, String b) {
        return !isBlank(a) ? a.trim() : trim(b);
    }

    private static String trim(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static String blankToNull(String s) {
        return trim(s);
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
