package com.example.chat.security.filter;

import com.example.chat.dto.TaskDTO;
import com.example.chat.security.service.impl.TaskCacheService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.util.Optional;

@Slf4j
@Component
public class ReadCachingFilter extends OncePerRequestFilter {

    private final ObjectMapper objectMapper;
    private final TaskCacheService taskCacheService;

    public ReadCachingFilter(TaskCacheService taskCacheService, ObjectMapper objectMapper) {
        this.taskCacheService = taskCacheService;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {

        log.info("ObjectMapper class = {}", objectMapper.getClass().getName());
        ContentCachingResponseWrapper wrappedResponse;
        if (response instanceof ContentCachingResponseWrapper) {
            wrappedResponse = (ContentCachingResponseWrapper) response;
            log.debug("already wrapped response");
        } else {
            wrappedResponse = new ContentCachingResponseWrapper(response);
        }
        boolean usingCachedResponse = false;

        try {

            log.info("Http method {} uri {}", request.getMethod(), request.getRequestURI());
            if ("/auth/login".equalsIgnoreCase(request.getRequestURI()) || !HttpMethod.GET.matches(request.getMethod())) {
                log.info("URI {} not eligible for idempotency", request.getRequestURI());
                filterChain.doFilter(request, response);
                return;
            }

            if (request.getRequestURI().matches("/tasks/[0-9]+")) {
                String taskId = request.getRequestURI().split("/")[2];
                Optional<TaskDTO> cachedTaskOpt = taskCacheService.getCachedTaskDTO(taskId);

                if (cachedTaskOpt.isPresent()) {
                    log.info("using cached response");
                    usingCachedResponse = true;
                    response.setStatus(HttpServletResponse.SC_OK);
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    objectMapper.writeValue(wrappedResponse.getOutputStream(), cachedTaskOpt.get());
                    return;
                }
            }

            filterChain.doFilter(request, wrappedResponse);

        } finally {
            if (HttpMethod.GET.matches(request.getMethod()) && !usingCachedResponse && wrappedResponse.getStatus() >= 200 && wrappedResponse.getStatus() < 300 && request.getRequestURI().matches("/tasks/[0-9]+")) {
                byte[] body = wrappedResponse.getContentAsByteArray();
                String responseBody = new String(body, wrappedResponse.getCharacterEncoding());
                log.info("Caching response: {}", responseBody);
                taskCacheService.cacheTaskDTO(responseBody);
            }
            wrappedResponse.copyBodyToResponse();
        }
    }
}
