package ru.itmo.booking.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.itmo.booking.domain.Booking;
import ru.itmo.booking.domain.BookingStatus;

import java.time.Instant;
import java.util.List;

/**
 * Booking repository.
 */
public interface BookingRepository extends JpaRepository<Booking, Long>, JpaSpecificationExecutor<Booking> {

    /**
     * Search by specification; the room is loaded by the same query to avoid N+1.
     *
     * @param spec     filter conditions
     * @param pageable pagination parameters
     * @return page of bookings
     */
    @Override
    @EntityGraph(attributePaths = "room")
    Page<Booking> findAll(Specification<Booking> spec, Pageable pageable);

    /**
     * Checks whether a period overlaps the room's bookings in the given status.
     *
     * @param roomId      room identifier
     * @param status      booking status
     * @param periodStart start of the period
     * @param periodEnd   end of the period
     * @return {@code true} if there is an overlap
     */
    @Query("""
            select count(b) > 0 from Booking b
            where b.room.id = :roomId and b.status = :status
              and b.startTime < :periodEnd and b.endTime > :periodStart""")
    boolean existsOverlapping(@Param("roomId") Long roomId, @Param("status") BookingStatus status,
                              @Param("periodStart") Instant periodStart, @Param("periodEnd") Instant periodEnd);

    /**
     * Returns the room's bookings that overlap the period, ordered by start time.
     *
     * @param roomId      room identifier
     * @param status      booking status
     * @param periodStart start of the period
     * @param periodEnd   end of the period
     * @return bookings within the period
     */
    @Query("""
            select b from Booking b
            where b.room.id = :roomId and b.status = :status
              and b.startTime < :periodEnd and b.endTime > :periodStart
            order by b.startTime""")
    List<Booking> findOverlapping(@Param("roomId") Long roomId, @Param("status") BookingStatus status,
                                  @Param("periodStart") Instant periodStart, @Param("periodEnd") Instant periodEnd);

    /**
     * Moves finished bookings to a new status in bulk.
     *
     * @param oldStatus current status
     * @param newStatus new status
     * @param now       the moment before which a booking must have ended
     * @return number of updated bookings
     */
    @Modifying
    @Query("update Booking b set b.status = :newStatus where b.status = :oldStatus and b.endTime < :now")
    int completeFinished(@Param("oldStatus") BookingStatus oldStatus, @Param("newStatus") BookingStatus newStatus,
                         @Param("now") Instant now);
}
