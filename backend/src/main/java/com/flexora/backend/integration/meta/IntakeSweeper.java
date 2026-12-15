package com.flexora.backend.integration.meta;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * The clock. The one that cannot fail.
 *
 * Everything the message-driven worker does, this would have done a minute
 * later - which is what lets the broker be optional, non-durable, and
 * switched off with a property without a lead ever going missing.
 */
@Component
public class IntakeSweeper {

    private static final Logger log = LoggerFactory.getLogger(IntakeSweeper.class);

    private final IntakeQueue queue;
    private final MetaProperties meta;

    public IntakeSweeper(IntakeQueue queue, MetaProperties meta) {
        this.queue = queue;
        this.meta = meta;
    }

    @Scheduled(fixedDelayString = "${app.intake.sweep-interval:PT1M}")
    public void sweep() {
        if (!meta.canRetrieve()) {
            return;
        }
        List<Long> claimed = queue.claimBatch();
        if (claimed.isEmpty()) {
            return;
        }
        log.debug("Sweep took {} lead(s)", claimed.size());
        claimed.forEach(queue::fill);
    }
}
