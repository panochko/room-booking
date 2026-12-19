package ru.itmo.booking.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import ru.itmo.booking.domain.Booking;
import ru.itmo.booking.domain.BookingStatus;
import ru.itmo.booking.domain.Room;

import java.time.Instant;

/**
 * Request body for booking a room.
 *
 * @param roomId     room identifier
 * @param startTime  start of the booking, in the future
 * @param endTime    end of the booking, after the start
 */
public record BookingRequest(
        @NotNull Long roomId,
        @NotNull @Future Instant startTime,
        @NotNull Instant endTime) {

    /**
     * Checks that the end is after the start.
     *
     * @return {@code true} if the period is valid or a time is missing
     */
    @AssertTrue(message = "End time must be after start time")
    public boolean isPeriodValid() {
        return startTime == null || endTime == null || endTime.isAfter(startTime);
    }

    /**
     * Creates a confirmed booking of the room.
     *
     * @param room the room
     * @return new entity
     */
    public Booking toEntity(Room room, String ownerEmail) {
        return Booking.builder().room(room).ownerEmail(ownerEmail).startTime(startTime)
                .endTime(endTime).status(BookingStatus.CONFIRMED).build();
    }
}
