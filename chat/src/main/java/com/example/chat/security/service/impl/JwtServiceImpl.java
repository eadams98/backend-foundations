package com.example.chat.security.service.impl;

import com.example.chat.security.service.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

@Slf4j
@Service
public class JwtServiceImpl implements JwtService {

    // temp for quick use
    /*
    private final SecretKey key = Keys.secretKeyFor(SignatureAlgorithm.HS256);
    private final long MILLIS_IN_SECOND = 1000L;
    private final long SECONDS_IN_MIN = 60L;
    private final long MINS_IN_HOUR = 60;
    private final long ttlMillis = MILLIS_IN_SECOND * SECONDS_IN_MIN * MINS_IN_HOUR; // 1 hour
    */

    private final SecretKey key;
    private final String secretString;
    private final long ttlMillis;

    public JwtServiceImpl(
            @Value("${app.jwt.secret}") String secretString,
            @Value("${app.jwt.ttlSeconds}") long ttlMillis
    ) {
        this.secretString = secretString;
        this.ttlMillis = ttlMillis;
        this.key = Keys.hmacShaKeyFor(secretString.getBytes());
    }

    /*@PostConstruct
    public void init() {
        this.key = Keys.hmacShaKeyFor(secretString.getBytes());
    }*/

    @Override
    public String generateToken(UserDetails user) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + ttlMillis);

        /* going to pull roles/authorities from DB/USER DETAILS SERVICE instead of storing int token as that will take token lifecycle before revocation of a role
        List<String> roles = user.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList());*/

        return Jwts.builder()
                .setSubject(user.getUsername())
                //.claim("roles", roles)
                .setIssuedAt(now)
                .setExpiration(expiryDate)
                .signWith(key)
                .compact();
    }

    @Override
    public String extractUsername(String token) {
        return parseClaims(token).getSubject();
    }

    @Override
    public boolean isTokenValid(String token) {
        try {
            Claims claims = parseClaims(token);
            String username = claims.getSubject();
            Date expirationDate = claims.getExpiration();
            return expirationDate != null && expirationDate.after(new Date());
        } catch (Exception e) {
            log.info("JWT TOKEN validation failed: {}", e.getMessage());
            return false;
        }
    }

    private Claims parseClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
}
