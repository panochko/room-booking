package ru.itmo.booking.domain;

/**
 * Booking status.
 */
public enum BookingStatus {

    /** The booking is active and occupies the room. */
    CONFIRMED,

    /** The booking was cancelled, the room is free. */
    CANCELLED,

    /** The booking time has passed. */
    COMPLETED
}
