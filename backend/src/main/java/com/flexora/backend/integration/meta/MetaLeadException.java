package com.flexora.backend.integration.meta;

public class MetaLeadException extends RuntimeException {

    public MetaLeadException(String message) {
        super(message);
    }

    public MetaLeadException(String message, Throwable cause) {
        super(message, cause);
    }
}
