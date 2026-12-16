package com.flexora.backend.integration.spi;


public interface SmsGateway {

    boolean isConfigured();


    void send(String phone, String text, String reference);
}
