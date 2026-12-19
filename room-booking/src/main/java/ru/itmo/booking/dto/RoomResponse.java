package ru.itmo.booking.dto;

import ru.itmo.booking.domain.Room;

/**
 * Room representation in API responses.
 *
 * @param id       identifier
 * @param name     name
 * @param capacity capacity
 * @param location location
 * @param active   whether the room can be booked
 */
public record RoomResponse(Long id, String name, int capacity, String location, boolean active) {

    /**
     * Builds a response from an entity.
     *
     * @param r room entity
     * @return DTO for the client
     */
    public static RoomResponse from(Room r) {
        return new RoomResponse(r.getId(), r.getName(), r.getCapacity(), r.getLocation(), r.isActive());
    }
}
