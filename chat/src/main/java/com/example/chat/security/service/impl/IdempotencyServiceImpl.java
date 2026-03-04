package com.example.chat.security.service.impl;

import com.example.chat.dto.TaskDTO;
import com.example.chat.security.IdempotencyRecord;
import com.example.chat.security.service.IdempotencyService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class IdempotencyServiceImpl implements IdempotencyService {

    // POST / write response caching
    private ConcurrentHashMap<String, IdempotencyRecord> cachedResponses = new ConcurrentHashMap<>();
    private final int CACHE_TTL = 10;

    @Override
    public Optional<IdempotencyRecord> retrieveCachedResponse(Authentication auth, String key, String uri) {

        String cacheKey = auth.getName() + ":" + uri + ":" + key;
        if (cachedResponses.containsKey(cacheKey)) {
            IdempotencyRecord cachedRecord = cachedResponses.get(cacheKey);
            if (Instant.now().isBefore(cachedRecord.createdAt().plusSeconds(CACHE_TTL))) {
                return Optional.of(cachedRecord);
            }
            log.info("response cached, but expired. Removing entry");
            cachedResponses.remove(cacheKey);
            return Optional.empty();
        }

        log.info("No cache response found");
        return Optional.empty();
    }

    @Override
    public void cacheResponse(Authentication auth, String key, String response, String uri) {
        String cacheKey = auth.getName() + ":" + uri + ":" + key;
        cachedResponses.put(cacheKey, new IdempotencyRecord(key, null, response, 200, Instant.now()));
    }
}
