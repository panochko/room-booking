package ru.itmo.booking.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import ru.itmo.booking.domain.Room;

import java.util.Optional;

/**
 * Room repository.
 */
public interface RoomRepository extends JpaRepository<Room, Long> {

    /**
     * Returns rooms with at least the given capacity.
     *
     * @param capacity minimum capacity
     * @param pageable pagination parameters
     * @return page of rooms
     */
    Page<Room> findByCapacityGreaterThanEqual(int capacity, Pageable pageable);

    /**
     * Finds a room and locks its row until the transaction ends ({@code SELECT ... FOR UPDATE}).
     * Concurrent bookings of the same room are queued.
     *
     * @param id room identifier
     * @return the room, if found
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Room> findWithLockById(Long id);
}
