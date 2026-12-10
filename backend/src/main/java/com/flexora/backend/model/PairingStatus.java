package com.flexora.backend.model;

/**
 * Where a match stands.
 *
 * Deliberately free of any verdict on the people involved. The client was
 * explicit that a match that goes nowhere is ordinary and not a failure, so
 * the last state is CLOSED - not "rejected", not "failed".
 */
public enum PairingStatus {

    /** Efrat has someone in mind; nobody has been told yet. */
    SUGGESTED,

    /** Each side has been given the other's details. */
    DETAILS_SHARED,

    /** They met. */
    MET,

    /** Still in touch, by their own account. */
    CONTINUING,

    /** Not ongoing. Says nothing about why. */
    CLOSED
}
