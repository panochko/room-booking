package ru.itmo.booking.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.itmo.booking.dto.BookingFilter;
import ru.itmo.booking.dto.BookingRequest;
import ru.itmo.booking.dto.BookingResponse;
import ru.itmo.booking.service.BookingService;

/**
 * Booking REST controller.
 */
@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService service;

    /**
     * Returns bookings with filtering, pagination and sorting.
     *
     * @param filter   filter parameters from the query string
     * @param pageable {@code page}, {@code size}, {@code sort} parameters
     * @return page of bookings
     */
    @GetMapping
    public Page<BookingResponse> search(BookingFilter filter, @PageableDefault(sort = "startTime") Pageable pageable,
                                        JwtAuthenticationToken auth) {
        return service.search(filter, pageable, auth.getName(), isAdmin(auth));
    }

    /**
     * Returns a booking by identifier.
     *
     * @param id identifier
     * @return the booking
     */
    @GetMapping("/{id}")
    public BookingResponse get(@PathVariable Long id, JwtAuthenticationToken auth) {
        return service.get(id, auth.getName(), isAdmin(auth));
    }

    /**
     * Creates a booking.
     *
     * @param request booking data
     * @return the created booking
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse create(@Valid @RequestBody BookingRequest request, JwtAuthenticationToken auth) {
        return service.create(request, auth.getName());
    }

    /**
     * Cancels a booking.
     *
     * @param id identifier
     * @return the cancelled booking
     */
    @PatchMapping("/{id}/cancel")
    public BookingResponse cancel(@PathVariable Long id, JwtAuthenticationToken auth) {
        return service.cancel(id, auth.getName(), isAdmin(auth));
    }

    private static boolean isAdmin(JwtAuthenticationToken auth) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }
}
