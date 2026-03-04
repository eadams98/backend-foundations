package com.example.chat.security.service;

import org.springframework.security.core.Authentication;

public interface RateLimitService {

    boolean canCallApi(Authentication authentication);

    void reduceAuthenticationCount(Authentication authentication);

}
