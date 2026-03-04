package com.example.chat.security.filter;

import com.example.chat.error.ApiError;
import com.example.chat.security.IdempotencyRecord;
import com.example.chat.security.service.IdempotencyService;
import com.example.chat.utility.ErrorUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.common.util.StringUtils;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Component
public class IdempotencyFilter extends OncePerRequestFilter {

    private final IdempotencyService idempotencyService;
    private final ObjectMapper objectMapper;

    private final String IDEMPOTENCY_HEADER = "id_req";

    public IdempotencyFilter(IdempotencyService idempotencyService, ObjectMapper objectMapper) {
        this.idempotencyService = idempotencyService;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String idempotencyKey = request.getHeader(IDEMPOTENCY_HEADER);
        ContentCachingResponseWrapper wrappedResponse = new ContentCachingResponseWrapper(response);
        boolean usingCachedResponse = false;

        try {
            //log.info("request method {}", request.getMethod());
            //I'd rather fail fast in the filter that actually matters instead of propagating it through chain
        /*if (response.getStatus() != 200) {
            log.info("response status was set to {} by some other filter. Will not run idempotency filter", response.getStatus());
            filterChain.doFilter(request, response);
            return;
        }*/

            if ("/auth/login".equalsIgnoreCase(request.getRequestURI()) || !HttpMethod.POST.matches(request.getMethod())) {
                log.info("URI {} not eligible for idempotency", request.getRequestURI());
                filterChain.doFilter(request, response);
                return;
            }

            if (StringUtils.isBlank(idempotencyKey)) {
                log.info("Missing mandatory idempotencyKey for POST endpoints: {}", idempotencyKey);
                response.setStatus(HttpStatus.BAD_REQUEST.value());
                /*Map<String, String> errorMap = new HashMap<>();
                errorMap.put("error", "MISSING_MANDATORY_HEADER");
                errorMap.put("message", "Missing mandatory Header: " + IDEMPOTENCY_HEADER);
                errorMap.put("path", request.getRequestURI());
                errorMap.put("timestamp", Instant.now().toString());
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);*/

                // gives valid json vs .write() which is just a string
                ApiError errorMessage = ErrorUtil.generateApiError(request.getRequestURI(), HttpStatus.BAD_REQUEST.getReasonPhrase(), "Missing mandatory Header: " + IDEMPOTENCY_HEADER);
                objectMapper.writeValue(response.getOutputStream(), errorMessage);
                return;
            }

            log.info("request hash: {}", request.hashCode());
            Optional<IdempotencyRecord> isCached = idempotencyService.retrieveCachedResponse(authentication, idempotencyKey, request.getRequestURI());
            log.info("response was cached: {}", isCached);

            if (isCached.isPresent()) {
                usingCachedResponse = true;
                IdempotencyRecord record = isCached.get();
                response.setStatus(record.statusCode());
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.getWriter().write(record.responseBody().toString());
                return;
            }

            filterChain.doFilter(request, wrappedResponse);
        } finally {
            if (HttpMethod.POST.matches(request.getMethod()) && !usingCachedResponse && wrappedResponse.getStatus() >= 200 && wrappedResponse.getStatus() < 300 && !"/auth/login".equalsIgnoreCase(request.getRequestURI())) {
                byte[] body = wrappedResponse.getContentAsByteArray();
                String responseBody = new String(body, wrappedResponse.getCharacterEncoding());
                log.info("Caching response: {}", responseBody);
                idempotencyService.cacheResponse(authentication, idempotencyKey, responseBody, request.getRequestURI());
            }
            wrappedResponse.copyBodyToResponse();
        }
    }
}
