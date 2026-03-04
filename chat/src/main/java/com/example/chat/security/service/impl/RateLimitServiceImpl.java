package com.example.chat.security.service.impl;

import com.example.chat.security.service.RateLimitService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Component
public class RateLimitServiceImpl implements RateLimitService {

    private static final int INITIAL_TOKENS_PER_USER = 5;

    // In-app, single-instance, "good enough" throttling:
    // - ConcurrentHashMap for thread-safe key access
    // - AtomicInteger per user for fast, atomic decrements under concurrency
    private final Map<String, AtomicInteger> authenticationRates = new ConcurrentHashMap<>();

    @Override
    public boolean canCallApi(Authentication authentication) {
        if (authentication == null) {
            return false;
        }

        final String username = authentication.getName();
        final AtomicInteger tokens = authenticationRates.computeIfAbsent(
                username,
                k -> new AtomicInteger(INITIAL_TOKENS_PER_USER)
        );

        // Atomically: if tokens > 0, decrement by 1 and allow.
        //	•	Thread A reads current = 1
        //	•	Thread B reads current = 1
        //	•	Thread A compareAndSet(1, 0) ✅ succeeds → returns true
        //	•	Thread B compareAndSet(1, 0) ❌ fails (because value is already 0)
        //	•	Thread B loops, reads current = 0
        //	•	Thread B sees current <= 0 → returns false
        while (true) {
            int current = tokens.get();
            if (current <= 0) {
                return false;
            }
            if (tokens.compareAndSet(current, current - 1)) {
                return true;
            }
        }
    }

    @Override
    public void reduceAuthenticationCount(Authentication authentication) {
        // NOTE: `canCallApi` now consumes a token when it returns true.
        // This method is retained for interface/backwards compatibility.
        // Prefer calling `canCallApi` once per request and remove any extra decrement calls.
        if (authentication == null) {
            return;
        }

        final String username = authentication.getName();
        final AtomicInteger tokens = authenticationRates.get(username);
        if (tokens == null) {
            return;
        }

        log.warn("reduceAuthenticationCount called for user {} but canCallApi already consumes tokens. Remove the extra decrement call.", username);
    }
}
