package com.flexora.backend.integration.meta;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;


@Component
@ConditionalOnProperty(name = "app.intake.dispatch.enabled", havingValue = "true", matchIfMissing = true)
public class IntakeDispatcher {

    static final String QUEUE = "intake.leads";

    private static final Logger log = LoggerFactory.getLogger(IntakeDispatcher.class);

    private final JmsTemplate jms;

    public IntakeDispatcher(JmsTemplate jms) {
        this.jms = jms;
    }


    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onRecorded(IntakeRecordedEvent event) {
        try {
            jms.convertAndSend(QUEUE, event.submissionId());
        } catch (RuntimeException e) {
            log.warn("Could not hand lead {} to a worker ({}); the sweep will take it",
                    event.submissionId(), e.getMessage());
        }
    }
}
