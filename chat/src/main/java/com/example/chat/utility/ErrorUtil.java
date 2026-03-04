package com.example.chat.utility;

import com.example.chat.error.ApiError;

import java.time.Instant;

public class ErrorUtil {

    public static ApiError generateApiError(String path, String error, String message) {
        return new ApiError(path, error, message, Instant.now());
    }

}
