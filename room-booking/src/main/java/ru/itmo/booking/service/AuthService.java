package ru.itmo.booking.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import ru.itmo.booking.domain.AppUser;
import ru.itmo.booking.domain.Role;
import ru.itmo.booking.dto.Credentials;
import ru.itmo.booking.dto.TokenResponse;
import ru.itmo.booking.repository.UserRepository;
import ru.itmo.booking.security.LoginThrottle;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

import static org.springframework.http.HttpStatus.*;

/** Registration, login and creation of the first administrator. */
@Slf4j
@Service
public class AuthService implements ApplicationRunner {

    private static final Duration TTL = Duration.ofMinutes(30);

    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final JwtEncoder jwt;
    private final LoginThrottle throttle;
    private final String adminEmail;
    private final String adminPassword;
    private final String dummyHash;

    public AuthService(UserRepository users, PasswordEncoder passwords, JwtEncoder jwt, LoginThrottle throttle,
                       @Value("${app.admin.email:}") String adminEmail,
                       @Value("${app.admin.password:}") String adminPassword) {
        this.users = users;
        this.passwords = passwords;
        this.jwt = jwt;
        this.throttle = throttle;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.dummyHash = passwords.encode("no-such-user-password");
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!adminEmail.isBlank() && adminPassword.length() >= 10 && !users.existsByEmail(normalize(adminEmail))) {
            users.save(new AppUser(normalize(adminEmail), passwords.encode(adminPassword), Role.ADMIN));
        }
    }

    public void register(Credentials c) {
        String email = normalize(c.email());
        if (users.existsByEmail(email)) {
            throw new ResponseStatusException(CONFLICT, "Cannot register with this email");
        }
        users.save(new AppUser(email, passwords.encode(c.password()), Role.USER));
    }

    public TokenResponse login(Credentials c, String ip) {
        String email = normalize(c.email());
        String key = email + "|" + ip;
        if (throttle.isBlocked(key)) {
            log.warn("security_event=login_blocked ip={}", ip);
            throw new ResponseStatusException(TOO_MANY_REQUESTS, "Too many attempts, try again later");
        }
        AppUser user = users.findByEmail(email).orElse(null);
        // The hash is always checked so that response time does not reveal whether the email exists.
        boolean ok = passwords.matches(c.password(), user == null ? dummyHash : user.getPasswordHash());
        if (user == null || !ok) {
            throttle.failed(key);
            log.warn("security_event=login_failed ip={}", ip);
            throw new ResponseStatusException(UNAUTHORIZED, "Invalid email or password");
        }
        throttle.succeeded(key);
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer("room-booking").subject(user.getEmail())
                .issuedAt(now).expiresAt(now.plus(TTL)).claim("role", user.getRole().name()).build();
        String token = jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new TokenResponse(token, TTL.toSeconds());
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
