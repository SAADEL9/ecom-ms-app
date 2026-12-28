package com.saad.creditservice.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/** In-memory sliding-window limiter for failed Discord link attempts (5 per 15 minutes per Discord id). */
@Component
public class FailedAttemptLimiter {

    static final int MAX_FAILURES = 5;
    static final Duration WINDOW = Duration.ofMinutes(15);

    private final Map<String, Deque<Instant>> failures = new HashMap<>();

    public synchronized void checkAllowed(String key, Instant now) {
        Deque<Instant> attempts = failures.get(key);
        if (attempts == null) {
            return;
        }
        prune(attempts, now);
        if (attempts.isEmpty()) {
            failures.remove(key);
            return;
        }
        if (attempts.size() >= MAX_FAILURES) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many failed link attempts, try again later");
        }
    }

    public synchronized void recordFailure(String key, Instant now) {
        Deque<Instant> attempts = failures.computeIfAbsent(key, k -> new ArrayDeque<>());
        prune(attempts, now);
        attempts.addLast(now);
    }

    public synchronized void reset(String key) {
        failures.remove(key);
    }

    private static void prune(Deque<Instant> attempts, Instant now) {
        Instant cutoff = now.minus(WINDOW);
        while (!attempts.isEmpty() && !attempts.peekFirst().isAfter(cutoff)) {
            attempts.removeFirst();
        }
    }
}
