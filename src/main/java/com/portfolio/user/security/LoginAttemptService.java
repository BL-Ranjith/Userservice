package com.portfolio.user.security;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simple in‑memory login‑attempt tracker.
 * Allows up to {@code MAX_ATTEMPT} failed attempts and then marks the user as locked.
 * Successful authentication clears the counter. An optional auto‑unlock after a timeout
 * is also provided.
 */
@Service
public class LoginAttemptService {

    private static final int MAX_ATTEMPT = 5;          // maximum allowed failures
    private static final long LOCK_TIME_MS = 15 * 60_000L; // 15 minutes auto‑unlock (optional)

    /** key → attempt info (count + lock timestamp) */
    private final Map<String, AttemptInfo> attempts = new ConcurrentHashMap<>();

    private static final class AttemptInfo {
        int count;
        Instant lockTime; // null while not locked
        AttemptInfo(int count) { this.count = count; }
    }

    /** Increment failure count; returns true if the user becomes locked. */
    public boolean loginFailed(String username) {
        AttemptInfo info = attempts.compute(username, (k, v) -> {
            if (v == null) {
                return new AttemptInfo(1);
            }
            v.count++;
            return v;
        });
        if (info.count >= MAX_ATTEMPT) {
            info.lockTime = Instant.now();
            return true;
        }
        return false;
    }

    /** Reset the counter after a successful login. */
    public void loginSucceeded(String username) {
        attempts.remove(username);
    }

    /** Check if the account is currently locked (and optionally auto‑unlock). */
    public boolean isBlocked(String username) {
        AttemptInfo info = attempts.get(username);
        if (info == null || info.lockTime == null) {
            return false;
        }
        // Auto‑unlock after configured period
        if (Instant.now().isAfter(info.lockTime.plusMillis(LOCK_TIME_MS))) {
            attempts.remove(username);
            return false;
        }
        return true;
    }
}
