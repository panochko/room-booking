package ru.itmo.booking.dto;

import jakarta.persistence.criteria.Path;
import org.springframework.data.jpa.domain.Specification;
import ru.itmo.booking.domain.Booking;
import ru.itmo.booking.domain.BookingStatus;

import java.time.Instant;

/**
 * Booking filter parameters; empty parameters are ignored.
 *
 * @param roomId     room identifier
 * @param ownerEmail exact owner email, case-insensitive
 * @param status     booking status
 * @param from       bookings starting no earlier than this moment
 * @param to         bookings starting no later than this moment
 */
public record BookingFilter(
        Long roomId,
        String ownerEmail,
        BookingStatus status,
        Instant from,
        Instant to) {

    /**
     * Builds a specification from the parameters that are set.
     *
     * @return specification for {@code findAll}
     */
    public Specification<Booking> toSpecification() {
        return Specification.allOf(
                roomId == null ? null : (root, query, cb) -> cb.equal(root.get("room").get("id"), roomId),
                ownerEmail == null || ownerEmail.isBlank() ? null
                        : (root, query, cb) -> cb.equal(cb.lower(root.get("ownerEmail")), ownerEmail.toLowerCase()),
                status == null ? null : (root, query, cb) -> cb.equal(root.get("status"), status),
                startsBetween(from, to));
    }

    private static Specification<Booking> startsBetween(Instant from, Instant to) {
        return from == null && to == null ? null : (root, query, cb) -> {
            Path<Instant> start = root.get("startTime");
            return cb.and(
                    from == null ? cb.conjunction() : cb.greaterThanOrEqualTo(start, from),
                    to == null ? cb.conjunction() : cb.lessThanOrEqualTo(start, to));
        };
    }
}
