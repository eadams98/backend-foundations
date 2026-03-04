package com.example.chat.security.service;

import com.example.chat.security.IdempotencyRecord;
import org.springframework.security.core.Authentication;

import java.util.Optional;

public interface IdempotencyService {

    public Optional<IdempotencyRecord> retrieveCachedResponse(Authentication auth, String key, String uri);

    public void cacheResponse(Authentication auth, String key, String response, String uri);

}
