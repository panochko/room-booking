package ru.itmo.booking.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.itmo.booking.dto.RoomRequest;
import ru.itmo.booking.dto.RoomResponse;
import ru.itmo.booking.dto.TimeSlot;
import ru.itmo.booking.service.BookingService;
import ru.itmo.booking.service.RoomService;

import java.time.LocalDate;
import java.util.List;

/**
 * Room REST controller.
 */
@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomController {

    private final RoomService rooms;
    private final BookingService bookings;

    /**
     * Returns rooms with pagination and sorting.
     *
     * @param minCapacity minimum capacity
     * @param pageable    {@code page}, {@code size}, {@code sort} parameters
     * @return page of rooms
     */
    @GetMapping
    public Page<RoomResponse> findAll(@RequestParam(defaultValue = "0") int minCapacity,
                                      @PageableDefault(sort = "id") Pageable pageable) {
        return rooms.findAll(minCapacity, pageable);
    }

    /**
     * Returns a room by identifier.
     *
     * @param id identifier
     * @return the room
     */
    @GetMapping("/{id}")
    public RoomResponse get(@PathVariable Long id) {
        return rooms.get(id);
    }

    /**
     * Returns the free slots of a room for one day in UTC.
     *
     * @param id   room identifier
     * @param date date in {@code yyyy-MM-dd} format
     * @return free slots
     */
    @GetMapping("/{id}/availability")
    public List<TimeSlot> availability(@PathVariable Long id,
                                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return bookings.availability(id, date);
    }

    /**
     * Creates a room.
     *
     * @param request room data
     * @return the created room
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoomResponse create(@Valid @RequestBody RoomRequest request) {
        return rooms.create(request);
    }

    /**
     * Fully updates a room.
     *
     * @param id      identifier
     * @param request new data
     * @return the updated room
     */
    @PutMapping("/{id}")
    public RoomResponse update(@PathVariable Long id, @Valid @RequestBody RoomRequest request) {
        return rooms.update(id, request);
    }

    /**
     * Deletes a room.
     *
     * @param id identifier
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        rooms.delete(id);
    }
}
