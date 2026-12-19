package ru.itmo.booking.dto;

import java.time.Instant;

/**
 * A free time slot of a room.
 *
 * @param from start of the slot
 * @param to   end of the slot
 */
public record TimeSlot(Instant from, Instant to) {
}
