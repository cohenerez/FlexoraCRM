package com.flexora.backend.integration.spi;

/**
 * Sending one SMS, without naming a provider.
 *
 * Same shape as MailGateway and FileGateway: the application talks to this,
 * and swapping Pulseem for another carrier is a new class and a property, not
 * a change anywhere that matters.
 */
public interface SmsGateway {

    /** False when no provider is set up, so callers can hide the feature. */
    boolean isConfigured();

    /**
     * @param phone     the recipient, in whatever form it was typed
     * @param text      the message
     * @param reference our own id for this send, echoed back by the provider
     * @throws com.flexora.backend.integration.sms.SmsRejectedException when the
     *         number will never accept it and retrying is pointless
     * @throws com.flexora.backend.integration.sms.SmsDeliveryException on any
     *         other failure, where a retry may work
     */
    void send(String phone, String text, String reference);
}
