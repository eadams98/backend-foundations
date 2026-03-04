package com.example.chat.security.service;

import org.springframework.security.core.userdetails.UserDetails;

public interface JwtService {

    public String generateToken(UserDetails user);

    public String extractUsername(String token);

    public boolean isTokenValid(String token);

}
