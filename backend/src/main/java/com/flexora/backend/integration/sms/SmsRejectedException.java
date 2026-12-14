package com.flexora.backend.integration.sms;


public class SmsRejectedException extends SmsDeliveryException {

    public SmsRejectedException(String message) {
        super(message);
    }
}
