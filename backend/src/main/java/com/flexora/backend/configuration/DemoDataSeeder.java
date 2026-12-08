package com.flexora.backend.configuration;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.flexora.backend.model.Event;
import com.flexora.backend.model.EventStatus;
import com.flexora.backend.model.Gender;
import com.flexora.backend.model.Invitation;
import com.flexora.backend.model.InvitationChannel;
import com.flexora.backend.model.InvitationStatus;
import com.flexora.backend.model.MatchPreferences;
import com.flexora.backend.model.Participant;
import com.flexora.backend.model.ParticipantSource;
import com.flexora.backend.model.ParticipantStatus;
import com.flexora.backend.repository.EventRepository;
import com.flexora.backend.repository.InvitationRepository;
import com.flexora.backend.repository.ParticipantRepository;

/**
 * Realistic Hebrew demo data, so a fresh database is something you can look at
 * instead of an empty screen.
 *
 * Runs only while the participants table is empty, and can be switched off with
 * app.demo-data.enabled=false — which is what the delivered configuration does.
 */
@Component
@Order(2)
@ConditionalOnProperty(name = "app.demo-data.enabled", havingValue = "true", matchIfMissing = true)
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final ParticipantRepository participantRepository;
    private final EventRepository eventRepository;
    private final InvitationRepository invitationRepository;

    public DemoDataSeeder(ParticipantRepository participantRepository,
                          EventRepository eventRepository,
                          InvitationRepository invitationRepository) {
        this.participantRepository = participantRepository;
        this.eventRepository = eventRepository;
        this.invitationRepository = invitationRepository;
    }

    @Override
    public void run(String... args) {
        if (participantRepository.count() > 0) {
            return;
        }

        List<Participant> women = List.of(
                person("נועה", "לוי", "0501000001", Gender.FEMALE, 1992, 4, 11, "תל אביב", ParticipantStatus.ACTIVE, ParticipantSource.META_LEAD_ADS, Gender.MALE, 30, 42),
                person("שירה", "כהן", "0501000002", Gender.FEMALE, 1989, 9, 2, "רמת גן", ParticipantStatus.ACTIVE, ParticipantSource.GOOGLE_FORM, Gender.MALE, 33, 45),
                person("מאיה", "פרץ", "0501000003", Gender.FEMALE, 1995, 1, 23, "תל אביב", ParticipantStatus.ACTIVE, ParticipantSource.REFERRAL, Gender.MALE, 28, 38),
                person("יעל", "אברהם", "0501000004", Gender.FEMALE, 1987, 6, 30, "הרצליה", ParticipantStatus.ACTIVE, ParticipantSource.META_LEAD_ADS, Gender.MALE, 35, 48),
                person("תמר", "מזרחי", "0501000005", Gender.FEMALE, 1993, 11, 8, "ראשון לציון", ParticipantStatus.ACTIVE, ParticipantSource.WHATSAPP, Gender.MALE, 30, 40),
                person("אביגיל", "ביטון", "0501000006", Gender.FEMALE, 1991, 3, 17, "ירושלים", ParticipantStatus.LEAD, ParticipantSource.GOOGLE_FORM, Gender.MALE, 31, 41),
                person("רוני", "שפירא", "0501000007", Gender.FEMALE, 1996, 8, 5, "חיפה", ParticipantStatus.ACTIVE, ParticipantSource.META_LEAD_ADS, Gender.MALE, 27, 36),
                person("הילה", "דהן", "0501000008", Gender.FEMALE, 1985, 12, 14, "פתח תקווה", ParticipantStatus.PAUSED, ParticipantSource.REFERRAL, Gender.MALE, 36, 50),
                person("ליאור", "גולן", "0501000009", Gender.FEMALE, 1994, 5, 21, "נתניה", ParticipantStatus.ACTIVE, ParticipantSource.MANUAL, Gender.MALE, 29, 39),
                person("דנה", "אלון", "0501000010", Gender.FEMALE, 1990, 2, 9, "גבעתיים", ParticipantStatus.ACTIVE, ParticipantSource.GOOGLE_FORM, Gender.MALE, 32, 43));

        List<Participant> men = List.of(
                person("איתי", "בן דוד", "0502000001", Gender.MALE, 1990, 7, 19, "תל אביב", ParticipantStatus.ACTIVE, ParticipantSource.META_LEAD_ADS, Gender.FEMALE, 28, 38),
                person("עומר", "חדד", "0502000002", Gender.MALE, 1986, 10, 3, "רמת גן", ParticipantStatus.ACTIVE, ParticipantSource.REFERRAL, Gender.FEMALE, 30, 40),
                person("יונתן", "סבג", "0502000003", Gender.MALE, 1993, 2, 27, "תל אביב", ParticipantStatus.ACTIVE, ParticipantSource.GOOGLE_FORM, Gender.FEMALE, 27, 36),
                person("אסף", "נחום", "0502000004", Gender.MALE, 1988, 4, 15, "הרצליה", ParticipantStatus.ACTIVE, ParticipantSource.META_LEAD_ADS, Gender.FEMALE, 31, 42),
                person("גיא", "רוזן", "0502000005", Gender.MALE, 1995, 9, 1, "ראשון לציון", ParticipantStatus.ACTIVE, ParticipantSource.WHATSAPP, Gender.FEMALE, 26, 35),
                person("אלעד", "טל", "0502000006", Gender.MALE, 1984, 11, 23, "ירושלים", ParticipantStatus.ACTIVE, ParticipantSource.MANUAL, Gender.FEMALE, 34, 46),
                person("נדב", "שמש", "0502000007", Gender.MALE, 1991, 6, 7, "חיפה", ParticipantStatus.LEAD, ParticipantSource.GOOGLE_FORM, Gender.FEMALE, 29, 39),
                person("רועי", "ברק", "0502000008", Gender.MALE, 1989, 1, 30, "פתח תקווה", ParticipantStatus.ACTIVE, ParticipantSource.REFERRAL, Gender.FEMALE, 30, 41),
                person("אורי", "זיו", "0502000009", Gender.MALE, 1997, 3, 12, "נתניה", ParticipantStatus.ACTIVE, ParticipantSource.META_LEAD_ADS, Gender.FEMALE, 25, 34),
                person("שחר", "אדרי", "0502000010", Gender.MALE, 1992, 8, 18, "גבעתיים", ParticipantStatus.ACTIVE, ParticipantSource.MANUAL, Gender.FEMALE, 28, 38));

        List<Participant> all = new ArrayList<>();
        all.addAll(women);
        all.addAll(men);
        participantRepository.saveAll(all);

        Event past = event("ערב היכרות ראשון — תל אביב",
                LocalDateTime.now().minusWeeks(6).withHour(20).withMinute(0).withSecond(0).withNano(0),
                "בר רוטשילד 12, תל אביב", 24, 28, 42, new BigDecimal("90.00"), EventStatus.HELD);

        Event upcoming = event("ערב היכרות — רמת גן",
                LocalDateTime.now().plusWeeks(3).withHour(20).withMinute(30).withSecond(0).withNano(0),
                "מסעדת ביאליק 8, רמת גן", 30, 28, 44, new BigDecimal("110.00"), EventStatus.OPEN);

        Event draft = event("ערב היכרות — ירושלים",
                LocalDateTime.now().plusMonths(2).withHour(19).withMinute(30).withSecond(0).withNano(0),
                "טרם נקבע", 20, 30, 45, null, EventStatus.DRAFT);

        eventRepository.saveAll(List.of(past, upcoming, draft));

        // Six people actually attended the first event. They are the ones the
        // duplicate-pair warning has to catch later.
        List<Participant> attendedPast = List.of(
                women.get(0), women.get(1), women.get(2),
                men.get(0), men.get(1), men.get(2));
        for (Participant participant : attendedPast) {
            invitationRepository.save(
                    invitation(past, participant, InvitationStatus.ATTENDED, InvitationChannel.WHATSAPP));
        }
        // One invited but never showed up, so NO_SHOW is represented too.
        invitationRepository.save(
                invitation(past, women.get(3), InvitationStatus.NO_SHOW, InvitationChannel.WHATSAPP));

        // The upcoming event deliberately re-invites three of those six, so
        // GET /api/events/{id}/met-pairs returns real pairs out of the box.
        invitationRepository.save(invitation(upcoming, women.get(0), InvitationStatus.CONFIRMED, InvitationChannel.WHATSAPP));
        invitationRepository.save(invitation(upcoming, women.get(1), InvitationStatus.INVITED, InvitationChannel.WHATSAPP));
        invitationRepository.save(invitation(upcoming, men.get(0), InvitationStatus.CONFIRMED, InvitationChannel.PHONE));
        invitationRepository.save(invitation(upcoming, men.get(3), InvitationStatus.INVITED, InvitationChannel.WHATSAPP));
        invitationRepository.save(invitation(upcoming, women.get(4), InvitationStatus.WAITLIST, InvitationChannel.WHATSAPP));
        invitationRepository.save(invitation(upcoming, men.get(4), InvitationStatus.DECLINED, InvitationChannel.WHATSAPP));

        logger.info("Seeded {} participants, 3 events and {} invitations",
                all.size(), invitationRepository.count());
    }

    private Participant person(String firstName, String lastName, String phone, Gender gender,
                               int birthYear, int birthMonth, int birthDay, String city,
                               ParticipantStatus status, ParticipantSource source,
                               Gender wants, int wantsAgeMin, int wantsAgeMax) {
        Participant participant = new Participant();
        participant.setFirstName(firstName);
        participant.setLastName(lastName);
        participant.setPhone(phone);
        participant.setEmail(null);
        participant.setGender(gender);
        participant.setBirthDate(LocalDate.of(birthYear, birthMonth, birthDay));
        participant.setCity(city);
        participant.setStatus(status);
        participant.setSource(source);
        participant.setMarketingConsent(true);

        MatchPreferences preferences = new MatchPreferences();
        preferences.setPreferredGender(wants);
        preferences.setAgeMin(wantsAgeMin);
        preferences.setAgeMax(wantsAgeMax);
        participant.setPreferences(preferences);

        return participant;
    }

    private Event event(String title, LocalDateTime startsAt, String location, Integer capacity,
                        Integer ageMin, Integer ageMax, BigDecimal price, EventStatus status) {
        Event event = new Event();
        event.setTitle(title);
        event.setStartsAt(startsAt);
        event.setLocation(location);
        event.setCapacity(capacity);
        event.setTargetAgeMin(ageMin);
        event.setTargetAgeMax(ageMax);
        event.setPrice(price);
        event.setStatus(status);
        return event;
    }

    private Invitation invitation(Event event, Participant participant,
                                  InvitationStatus status, InvitationChannel channel) {
        Invitation invitation = new Invitation();
        invitation.setEvent(event);
        invitation.setParticipant(participant);
        invitation.setStatus(status);
        invitation.setChannel(channel);
        if (status != InvitationStatus.INVITED) {
            invitation.setRespondedAt(LocalDateTime.now().minusDays(2));
        }
        return invitation;
    }
}
