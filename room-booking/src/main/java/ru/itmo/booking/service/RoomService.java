package ru.itmo.booking.service;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.booking.domain.Room;
import ru.itmo.booking.dto.RoomRequest;
import ru.itmo.booking.dto.RoomResponse;
import ru.itmo.booking.repository.RoomRepository;

/**
 * Room management business logic.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoomService {

    private final RoomRepository repository;

    /**
     * Returns a page of rooms with at least the given capacity.
     *
     * @param minCapacity minimum capacity
     * @param pageable    pagination parameters
     * @return page of rooms
     */
    public Page<RoomResponse> findAll(int minCapacity, Pageable pageable) {
        return repository.findByCapacityGreaterThanEqual(minCapacity, pageable).map(RoomResponse::from);
    }

    /**
     * Returns a room by identifier.
     *
     * @param id identifier
     * @return the room
     * @throws EntityNotFoundException if the room is not found
     */
    public RoomResponse get(Long id) {
        return RoomResponse.from(find(id));
    }

    /**
     * Creates a room.
     *
     * @param request room data
     * @return the created room
     */
    @Transactional
    public RoomResponse create(RoomRequest request) {
        return RoomResponse.from(repository.save(request.applyTo(new Room())));
    }

    /**
     * Fully updates a room.
     *
     * @param id      identifier
     * @param request new data
     * @return the updated room
     * @throws EntityNotFoundException if the room is not found
     */
    @Transactional
    public RoomResponse update(Long id, RoomRequest request) {
        return RoomResponse.from(request.applyTo(find(id)));
    }

    /**
     * Deletes a room; the database will not allow it if the room has bookings.
     *
     * @param id identifier
     * @throws EntityNotFoundException if the room is not found
     */
    @Transactional
    public void delete(Long id) {
        repository.delete(find(id));
    }

    private Room find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Room with id=" + id + " not found"));
    }
}
