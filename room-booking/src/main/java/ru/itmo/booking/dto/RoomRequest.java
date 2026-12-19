package ru.itmo.booking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import ru.itmo.booking.domain.Room;

/**
 * Request body for creating or fully updating a room.
 *
 * @param name     unique name
 * @param capacity capacity, in people
 * @param location location
 * @param active   whether the room can be booked; the room is active if omitted
 */
public record RoomRequest(
        @NotBlank String name,
        @Positive int capacity,
        String location,
        Boolean active) {

    /**
     * Copies the request values into an entity.
     *
     * @param room target entity
     * @return the same entity
     */
    public Room applyTo(Room room) {
        room.setName(name);
        room.setCapacity(capacity);
        room.setLocation(location);
        room.setActive(active == null || active);
        return room;
    }
}
