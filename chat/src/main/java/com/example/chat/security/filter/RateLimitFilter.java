package com.example.chat.security.filter;

import com.example.chat.error.ApiError;
import com.example.chat.security.service.RateLimitService;
import com.example.chat.utility.ErrorUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
public class RateLimitFilter extends OncePerRequestFilter  {

    private final RateLimitService rateLimitService;
    private final ObjectMapper objectMapper;

    public RateLimitFilter (RateLimitService rateLimitService, ObjectMapper objectMapper) {
        this.rateLimitService = rateLimitService;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {

        if ("/auth/login".equalsIgnoreCase(request.getRequestURI())) {
            filterChain.doFilter(request, response);
            return;
        }

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()) {
            if(rateLimitService.canCallApi(authentication))
                // updated to make canCallApi method to make thread safe. chacks and updates to avoid race condition
                rateLimitService.reduceAuthenticationCount(authentication);
            else {
                log.info("unable to honor request due to rate limit");
                response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                Map<String, String> errorMap = new HashMap<>();
                /*errorMap.put("error", "Too Many Request");
                errorMap.put("message", "too many request for " + authentication.getName() + ", please try again later.");
                errorMap.put("path", request.getRequestURI());
                errorMap.put("timestamp", Instant.now().toString());*/
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.setHeader("Retry-After", "60");

                // gives valid json vs .write() which is just a string
                ApiError errorMessage = ErrorUtil.generateApiError(request.getRequestURI(), HttpStatus.TOO_MANY_REQUESTS.getReasonPhrase(), "too many request for " + authentication.getName() + ", please try again later.");
                objectMapper.writeValue(response.getOutputStream(), errorMessage);
                return;
            }
        }
        filterChain.doFilter(request, response);
    }
}
