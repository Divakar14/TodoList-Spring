package com.example.todolistapi.security;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.example.todolistapi.exception.RateLimitExceededException;

@Component
public class LoginRateLimiter {

    private final int maxAttempts;
    private final Duration window;
    private final Map<String, AttemptWindow> attempts = new ConcurrentHashMap<>();

    public LoginRateLimiter(
        @Value("${app.security.login-rate-limit.max-attempts}") int maxAttempts,
        @Value("${app.security.login-rate-limit.window-seconds}") long windowSeconds
    ) {
        this.maxAttempts = maxAttempts;
        this.window = Duration.ofSeconds(windowSeconds);
    }

    public void checkLimit(String key) {
        AttemptWindow attemptWindow = attempts.compute(key, (ignored, current) -> {
            Instant now = Instant.now();
            if (current == null || current.expiresAt().isBefore(now)) {
                return new AttemptWindow(1, now.plus(window));
            }
            return new AttemptWindow(current.attempts() + 1, current.expiresAt());
        });

        if (attemptWindow.attempts() > maxAttempts) {
            throw new RateLimitExceededException("Too many login attempts. Please try again later.");
        }
    }

    private record AttemptWindow(int attempts, Instant expiresAt) {
    }
}
