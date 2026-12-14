package com.flexora.backend.integration.spi;

import java.util.List;

import com.flexora.backend.integration.spi.model.MailMessage;
import com.flexora.backend.integration.spi.model.MailSummary;
import com.flexora.backend.integration.spi.model.OutgoingMail;


public interface MailGateway {

    /** Provider-neutral search string, passed through to whatever the provider supports. */
    List<MailSummary> list(Integer appUserId, String query, int limit);

    MailMessage get(Integer appUserId, String messageId);

    void send(Integer appUserId, OutgoingMail mail);
}
