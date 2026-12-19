package ru.itmo.booking.security;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limits password guessing: after 5 failures within 15 minutes, login is blocked for the email + IP pair.
 * Kept in the memory of a single application instance.
 */
@Component
public class LoginThrottle {

    static final int MAX_FAILURES = 5;
    static final Duration WINDOW = Duration.ofMinutes(15);

    private record Attempts(int count, Instant since) {
    }

    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();
    private final Clock clock = Clock.systemUTC();

    public boolean isBlocked(String key) {
        Attempts a = attempts.get(key);
        if (a == null) {
            return false;
        }
        if (a.since().plus(WINDOW).isBefore(clock.instant())) {
            attempts.remove(key);
            return false;
        }
        return a.count() >= MAX_FAILURES;
    }

    public void failed(String key) {
        Instant now = clock.instant();
        attempts.values().removeIf(a -> a.since().plus(WINDOW).isBefore(now));
        attempts.merge(key, new Attempts(1, now), (old, n) -> new Attempts(old.count() + 1, old.since()));
    }

    public void succeeded(String key) {
        attempts.remove(key);
    }
}
