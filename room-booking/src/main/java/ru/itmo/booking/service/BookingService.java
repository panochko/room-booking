package ru.itmo.booking.service;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.itmo.booking.domain.Booking;
import ru.itmo.booking.domain.Room;
import ru.itmo.booking.dto.BookingFilter;
import ru.itmo.booking.dto.BookingRequest;
import ru.itmo.booking.dto.BookingResponse;
import ru.itmo.booking.dto.TimeSlot;
import ru.itmo.booking.repository.BookingRepository;
import ru.itmo.booking.repository.RoomRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import static org.springframework.http.HttpStatus.CONFLICT;
import static ru.itmo.booking.domain.BookingStatus.CANCELLED;
import static ru.itmo.booking.domain.BookingStatus.COMPLETED;
import static ru.itmo.booking.domain.BookingStatus.CONFIRMED;

/**
 * Room booking business logic.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookingService {

    private final BookingRepository bookings;
    private final RoomRepository rooms;

    /**
     * Returns a page of bookings matching the filter.
     *
     * @param filter   filter parameters
     * @param pageable pagination and sorting parameters
     * @return page of bookings
     */
    public Page<BookingResponse> search(BookingFilter filter, Pageable pageable, String user, boolean admin) {
        if (!admin) {
            // A regular user sees only their own bookings, whatever the filter says.
            filter = new BookingFilter(filter.roomId(), user, filter.status(), filter.from(), filter.to());
        }
        return bookings.findAll(filter.toSpecification(), pageable).map(BookingResponse::from);
    }

    /**
     * Returns a booking by identifier.
     *
     * @param id identifier
     * @return the booking
     * @throws EntityNotFoundException if the booking is not found
     */
    public BookingResponse get(Long id, String user, boolean admin) {
        return BookingResponse.from(findAccessible(id, user, admin));
    }

    /**
     * Creates a booking. The room row is locked until the transaction ends, so the overlap check
     * and the insert are atomic and double booking is impossible.
     *
     * @param request booking data
     * @return the created booking
     * @throws EntityNotFoundException if the room is not found
     * @throws ResponseStatusException {@code 409} if the room is inactive or already booked for that time
     */
    @Transactional
    public BookingResponse create(BookingRequest request, String user) {
        Room room = rooms.findWithLockById(request.roomId()).orElseThrow(() -> roomNotFound(request.roomId()));
        if (!room.isActive()) {
            throw new ResponseStatusException(CONFLICT, "The room is not available for booking");
        }
        if (bookings.existsOverlapping(room.getId(), CONFIRMED, request.startTime(), request.endTime())) {
            throw new ResponseStatusException(CONFLICT, "The room is already booked for the selected time");
        }
        return BookingResponse.from(bookings.save(request.toEntity(room, user)));
    }

    /**
     * Cancels a booking that has not started yet.
     *
     * @param id identifier
     * @return the cancelled booking
     * @throws EntityNotFoundException if the booking is not found
     * @throws ResponseStatusException {@code 409} if the booking has already started, was cancelled or is completed
     */
    @Transactional
    public BookingResponse cancel(Long id, String user, boolean admin) {
        Booking booking = findAccessible(id, user, admin);
        if (booking.getStatus() != CONFIRMED || !booking.getStartTime().isAfter(Instant.now())) {
            throw new ResponseStatusException(CONFLICT, "Only a booking that has not started yet can be cancelled");
        }
        booking.setStatus(CANCELLED);
        return BookingResponse.from(booking);
    }

    /**
     * Returns the free slots of a room for one day in UTC.
     *
     * @param roomId room identifier
     * @param date   date
     * @return free slots in chronological order
     * @throws EntityNotFoundException if the room is not found
     */
    public List<TimeSlot> availability(Long roomId, LocalDate date) {
        if (!rooms.existsById(roomId)) {
            throw roomNotFound(roomId);
        }
        Instant dayStart = date.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant dayEnd = dayStart.plus(1, ChronoUnit.DAYS);
        List<TimeSlot> free = new ArrayList<>();
        Instant cursor = dayStart;
        for (Booking b : bookings.findOverlapping(roomId, CONFIRMED, dayStart, dayEnd)) {
            if (b.getStartTime().isAfter(cursor)) {
                free.add(new TimeSlot(cursor, b.getStartTime()));
            }
            if (b.getEndTime().isAfter(cursor)) {
                cursor = b.getEndTime();
            }
        }
        if (cursor.isBefore(dayEnd)) {
            free.add(new TimeSlot(cursor, dayEnd));
        }
        return free;
    }

    /**
     * Once a minute, moves past bookings to the {@code COMPLETED} status.
     */
    @Scheduled(fixedDelay = 60_000)
    @Transactional
    public void completeFinished() {
        int count = bookings.completeFinished(CONFIRMED, COMPLETED, Instant.now());
        if (count > 0) {
            log.info("Bookings completed: {}", count);
        }
    }

    /** Someone else's booking looks the same as a missing one, so identifiers cannot be enumerated. */
    private Booking findAccessible(Long id, String user, boolean admin) {
        return bookings.findById(id)
                .filter(b -> admin || b.getOwnerEmail().equals(user))
                .orElseThrow(() -> new EntityNotFoundException("Booking with id=" + id + " not found"));
    }

    private static EntityNotFoundException roomNotFound(Long id) {
        return new EntityNotFoundException("Room with id=" + id + " not found");
    }
}
