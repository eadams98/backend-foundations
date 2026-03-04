package com.example.chat.controller;
import com.example.chat.config.UserDetailsConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.core.AuthenticationException;

import java.util.stream.Collectors;

import com.example.chat.dto.LoginRequest;
import com.example.chat.security.service.JwtService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthController(AuthenticationManager authenticationManager, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestBody LoginRequest loginRequest) {
        String username = loginRequest == null ? null : loginRequest.getUsername();
        String password = loginRequest == null ? null : loginRequest.getPassword();

        log.info("/auth/login hit. username='{}', passwordNull={}, passwordLen={} | authManagerType={}",
                username,
                password == null,
                password == null ? null : password.length(),
                authenticationManager.getClass().getName());

        if (authenticationManager instanceof ProviderManager pm) {
            String providers = pm.getProviders().stream()
                    .map(p -> p.getClass().getSimpleName())
                    .collect(Collectors.joining(", "));
            log.info("Authentication providers: {}", providers);
        }

        try {
            //log.info("cooked: {}",UserDetailsConfig.userMap);
            //log.info("user: {}", UserDetailsConfig.userMap.get((username)));
            Authentication auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(username, password)
            );

            UserDetails user = (UserDetails) auth.getPrincipal();
            String token = jwtService.generateToken(user);

            return ResponseEntity.ok(Map.of("token", token));
        } catch (BadCredentialsException e) {
            // Key diagnosis: if passwordLen is 0/null here on the 2nd call, something upstream is consuming the request body
            log.warn("Login failed: Bad credentials for username='{}'", username);
            throw e;
        } catch (AuthenticationException e) {
            log.warn("Login failed: {} for username='{}'", e.getClass().getSimpleName(), username);
            throw e;
        }
    }

}
