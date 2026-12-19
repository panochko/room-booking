package ru.itmo.booking.dto;

import ru.itmo.booking.domain.Booking;
import ru.itmo.booking.domain.BookingStatus;

import java.time.Instant;

/**
 * Booking representation in API responses.
 *
 * @param id         identifier
 * @param roomId     room identifier
 * @param roomName   room name
 * @param ownerEmail owner email
 * @param startTime  start
 * @param endTime    end
 * @param status     status
 */
public record BookingResponse(
        Long id,
        Long roomId,
        String roomName,
        String ownerEmail,
        Instant startTime,
        Instant endTime,
        BookingStatus status) {

    /**
     * Builds a response from an entity.
     *
     * @param b booking entity
     * @return DTO for the client
     */
    public static BookingResponse from(Booking b) {
        return new BookingResponse(b.getId(), b.getRoom().getId(), b.getRoom().getName(),
                b.getOwnerEmail(), b.getStartTime(), b.getEndTime(), b.getStatus());
    }
}
