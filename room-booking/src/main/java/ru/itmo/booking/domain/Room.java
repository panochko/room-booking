package ru.itmo.booking.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Meeting room.
 */
@Entity
@Table(name = "rooms")
@Getter
@Setter
@NoArgsConstructor
public class Room {

    /** Identifier. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Unique name. */
    @Column(nullable = false, unique = true)
    private String name;

    /** Capacity, in people. */
    @Column(nullable = false)
    private int capacity;

    /** Location, for example the floor. */
    private String location;

    /** Whether the room can be booked. */
    @Column(nullable = false)
    private boolean active = true;
}
