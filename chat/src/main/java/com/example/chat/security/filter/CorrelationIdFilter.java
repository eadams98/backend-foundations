package com.example.chat.security.filter;

import io.micrometer.common.util.StringUtils;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
@Slf4j
public class CorrelationIdFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {

        String reqId = request.getHeader("X-Request-Id");

        if (!StringUtils.isBlank(reqId))
            log.info("Corredlation id from request headers: {}", reqId);
        else {
            reqId = UUID.randomUUID().toString();
            log.info("No X-Request-Id header. Generated: {}", reqId);
        }

        response.addHeader("X-Response-Id", reqId);
        filterChain.doFilter(request, response);
    }
}
