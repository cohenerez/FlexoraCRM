package com.flexora.backend.model;

/** What happened to an inbound lead. */
public enum IntakeStatus {

    /** A new participant was created from it. */
    CREATED,

    /** It matched someone already in the book, who was updated or left alone. */
    MATCHED,

    /** Efrat has to decide. The reason says why. */
    NEEDS_REVIEW,

    /** She looked and said no. */
    DISMISSED
}
