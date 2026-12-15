package com.flexora.backend.integration.meta;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;


@Component
@ConditionalOnProperty(name = "app.intake.dispatch.enabled", havingValue = "true", matchIfMissing = true)
public class IntakeJmsWorker {

    private final IntakeQueue queue;
    private final MetaProperties meta;

    public IntakeJmsWorker(IntakeQueue queue, MetaProperties meta) {
        this.queue = queue;
        this.meta = meta;
    }

    @JmsListener(destination = IntakeDispatcher.QUEUE)
    public void onDispatched(Long submissionId) {
        if (!meta.canRetrieve()) {
            return;
        }

        if (queue.claimOne(submissionId)) {
            queue.fill(submissionId);
        }
    }
}
