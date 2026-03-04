package com.example.chat.security.filter;

import com.example.chat.error.ApiError;
import com.example.chat.security.service.JwtService;
import com.example.chat.security.service.impl.JwtServiceImpl;
import com.example.chat.utility.ErrorUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/*
 * Stateless JWT authentication filter.
 *
 * For each request:
 * 1. Extract Bearer token from Authorization header.
 * 2. Validate signature and expiration.
 * 3. Load user details from UserDetailsService.
 * 4. Reconstruct Authentication object.
 * 5. Set Authentication into SecurityContextHolder.
 *
 * No session is created. Authentication exists only for request lifecycle.
 */
/*
Client -req> securityFilterChain -> [jwtFilter -> usernamePasswordFilter] -authenticated?> controller
 */
@Slf4j
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;
    private final ObjectMapper objectMapper;

    public JwtAuthFilter(JwtService jwtService, UserDetailsService userDetailsService, ObjectMapper objectMapper) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {

        //log.info("http resp status: {}", response.getStatus());

        if ("/auth/login".equalsIgnoreCase(request.getRequestURI())) {
            filterChain.doFilter(request, response);
            return;
        }

        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.split(" ")[1];
            if (jwtService.isTokenValid(token)) {
                String username = jwtService.extractUsername(token);
                UserDetails user = userDetailsService.loadUserByUsername(username);
                // no need to explicatly throw 401 as it will be taken care of by the spring security when we don't add user into context
                UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
                SecurityContextHolder.getContext().setAuthentication(authenticationToken);
                log.info("Authentication successful. USER {} has roles {}", username, user.getAuthorities());

                Authentication a = SecurityContextHolder.getContext().getAuthentication();
                log.info("Auth type={}, isAuth={}, authorities={}",
                        a == null ? null : a.getClass().getSimpleName(),
                        a != null && a.isAuthenticated(),
                        a == null ? null : a.getAuthorities());
            } else {
                formateErrorResponse(request, response);
                return;
            }
        } else {
            formateErrorResponse(request, response);
            return;
        }


        log.info("JWT filter executing for {}", request.getRequestURI());
        filterChain.doFilter(request, response);
    }

    private void formateErrorResponse(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        /*Map<String, String> errorMap = new HashMap<>();
        errorMap.put("error", "Unauthorized");
        errorMap.put("message", "Missing or invalid token");
        errorMap.put("path", request.getRequestURI());
        errorMap.put("timestamp", Instant.now().toString());
         */
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);

        // gives valid json vs .write() which is just a string
        ApiError errorMessage = ErrorUtil.generateApiError(request.getRequestURI(), HttpStatus.UNAUTHORIZED.getReasonPhrase(), "Missing or invalid token");
        objectMapper.writeValue(response.getOutputStream(), errorMessage);
        return;
    }
}
