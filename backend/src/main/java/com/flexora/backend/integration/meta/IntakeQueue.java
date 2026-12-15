package com.flexora.backend.integration.meta;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.flexora.backend.dto.IntakeLead;
import com.flexora.backend.model.IntakeStatus;
import com.flexora.backend.model.IntakeSubmission;
import com.flexora.backend.repository.IntakeSubmissionRepository;
import com.flexora.backend.service.IntakeService;


@Component
public class IntakeQueue {

    private static final Logger log = LoggerFactory.getLogger(IntakeQueue.class);

    /** After this many failures it has stopped being a transient problem. */
    private static final int GIVE_UP_AFTER = 8;

    private final IntakeSubmissionRepository submissions;
    private final MetaLeadClient leads;
    private final IntakeService intake;

    @Value("${app.intake.visibility-timeout:PT5M}")
    private Duration visibilityTimeout;

    @Value("${app.intake.batch-size:50}")
    private int batchSize;

    public IntakeQueue(IntakeSubmissionRepository submissions,
                       MetaLeadClient leads,
                       IntakeService intake) {
        this.submissions = submissions;
        this.leads = leads;
        this.intake = intake;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public List<Long> claimBatch() {
        List<IntakeSubmission> rows = submissions.claimBatch(cutoff(), batchSize);
        rows.forEach(this::markClaimed);
        return submissions.saveAll(rows).stream().map(IntakeSubmission::getId).toList();
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean claimOne(Long id) {
        Optional<IntakeSubmission> row = submissions.claimOne(id, cutoff());
        row.ifPresent(r -> {
            markClaimed(r);
            submissions.save(r);
        });
        return row.isPresent();
    }

    private void markClaimed(IntakeSubmission row) {
        LocalDateTime now = LocalDateTime.now();
        row.setStatus(IntakeStatus.IN_FLIGHT);
        row.setClaimedAt(now);
        row.setAttempts(row.getAttempts() + 1);
        row.setLastAttemptAt(now);
    }

    private LocalDateTime cutoff() {
        return LocalDateTime.now().minus(visibilityTimeout);
    }


    public void fill(Long id) {
        IntakeSubmission row = submissions.findById(id).orElse(null);
        if (row == null || row.getStatus() != IntakeStatus.IN_FLIGHT) {
            return;
        }
        try {
            IntakeLead lead = leads.fetch(row.getExternalId());

            intake.submit(lead);
            log.info("Filled in Meta lead {}", row.getExternalId());
        } catch (MetaLeadException e) {
            giveUpOrRetry(id, e.getMessage());
        } catch (RuntimeException e) {
            log.error("Filling in Meta lead {} failed", id, e);
            giveUpOrRetry(id, e.toString());
        }
    }


    public void giveUpOrRetry(Long id, String error) {
        submissions.findById(id).ifPresent(row -> {
            row.setLastError(error == null ? "שגיאה לא ידועה"
                    : error.substring(0, Math.min(error.length(), 480)));
            if (row.getAttempts() >= GIVE_UP_AFTER) {
                row.setStatus(IntakeStatus.NEEDS_REVIEW);
                row.setClaimedAt(null);
                row.setReason("הליד התקבל ממטא אך לא ניתן היה למשוך את פרטיו: " + row.getLastError());
                log.error("Giving up on Meta lead {} after {} attempts; it is now in the review queue",
                        row.getExternalId(), row.getAttempts());
            } else {

                row.setStatus(IntakeStatus.PENDING_FETCH);
                row.setClaimedAt(null);
                log.warn("Attempt {} on Meta lead {} failed: {}",
                        row.getAttempts(), row.getExternalId(), row.getLastError());
            }
            submissions.save(row);
        });
    }
}
