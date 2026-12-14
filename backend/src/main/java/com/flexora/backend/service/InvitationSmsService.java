package com.flexora.backend.service;

import java.util.Map;

public interface InvitationSmsService {

    boolean isConfigured();
    Map<String, Object> sendForEvent(Long eventId, String template);
}
