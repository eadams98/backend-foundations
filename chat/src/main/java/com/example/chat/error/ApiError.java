package com.example.chat.error;

import java.time.Instant;

public record ApiError(
        String path,
        String error,
        String message,
        Instant timestamp
) { }
