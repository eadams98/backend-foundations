package com.example.chat.security.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;

@Slf4j
@Component
public class AuditFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        long start = System.nanoTime();
        try {
            filterChain.doFilter(request, response);
        } finally {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            String username = (authentication == null || authentication.getName() == null) ? "NONE" : authentication.getName();
            long ms = (System.nanoTime() - start) / 1_000_000;
            log.info("{} - User: {} accessed {} with result {}, ms = {}", response.getHeader("X-Response-Id"), username, request.getRequestURI()+"?"+(request.getQueryString() == null ? "" : request.getQueryString()), response.getStatus(), ms);
        }
    }
}
