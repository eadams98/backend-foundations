package com.example.chat.security;

import java.time.Instant;

public record IdempotencyRecord(
        String key,
        String requestHash,   // optional but recommended
        String responseBody,
        int statusCode,
        Instant createdAt
) { }
