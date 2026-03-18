package com.example.chat.security.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class MdcFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        long start = System.nanoTime();
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            String usernme = (authentication != null) ? authentication.getName() : "ANON";

            MDC.put("requestId", response.getHeader("X-Response-Id"));
            MDC.put("user", usernme);
            filterChain.doFilter(request, response);
            MDC.put("execTime", String.valueOf((System.nanoTime() - start) / 1_000_000));
        } finally {
            // CRITICAL: Clear MDC data after the request is complete
            MDC.remove("requestId");
            MDC.remove("execTime");
        }
    }
}

