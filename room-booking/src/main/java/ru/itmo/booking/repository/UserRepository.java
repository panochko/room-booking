package ru.itmo.booking.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.booking.domain.AppUser;

import java.util.Optional;

public interface UserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByEmail(String email);
    boolean existsByEmail(String email);
}
