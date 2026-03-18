package com.example.chat.config;

import com.example.chat.error.ApiError;
import com.example.chat.security.filter.*;
import com.example.chat.utility.ErrorUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.util.matcher.RegexRequestMatcher;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final ObjectMapper objectMapper;
    private final AuditFilter auditFilter;
    private final JwtAuthFilter jwtAuthFilter;
    private final RateLimitFilter rateLimitFilter;
    private final IdempotencyFilter idempotencyFilter;
    //private final ReadCachingFilter readCachingFilter;
    private final CorrelationIdFilter correlationIdFilter;
    private final MdcFilter mdcFilter;

    SecurityConfig(ObjectMapper objectMapper, AuditFilter auditFilter, JwtAuthFilter jwtAuthFilter, RateLimitFilter rateLimitFilter, IdempotencyFilter idempotencyFilter, CorrelationIdFilter correlationIdFilter, MdcFilter mdcFilter) {
        this.objectMapper = objectMapper;
        this.auditFilter = auditFilter;
        this.jwtAuthFilter = jwtAuthFilter;
        this.rateLimitFilter = rateLimitFilter;
        this.idempotencyFilter = idempotencyFilter;
        //this.readCachingFilter = readCachingFilter;
        this.correlationIdFilter = correlationIdFilter;
        this.mdcFilter = mdcFilter;
    }

    // @Component makes it A Spring bean
    // AND automatically registered as a servlet filter (will show up in filter chain even if you have it commented out below)
    // AND possibly added again to Spring Security filter chain
    @Bean
    public FilterRegistrationBean<RateLimitFilter> rateLimitFilterRegistration(RateLimitFilter filter) {
        // stop spring from autowiring OncePerFilter beans.
        // ex: my rateLimitingFilter was being registered even though I had it commented out
        FilterRegistrationBean<RateLimitFilter> reg = new FilterRegistrationBean<>(filter);
        reg.setEnabled(false);
        return reg;
    }

    @Bean
    public FilterRegistrationBean<IdempotencyFilter> idempotencyFilterRegistration(IdempotencyFilter filter) {
        // stop spring from autowiring OncePerFilter beans.
        // ex: my rateLimitingFilter was being registered even though I had it commented out
        FilterRegistrationBean<IdempotencyFilter> reg = new FilterRegistrationBean<>(filter);
        reg.setEnabled(false);
        return reg;
    }

    @Bean
    public FilterRegistrationBean<ReadCachingFilter> readCachingFilterRegistration(ReadCachingFilter filter) {
        // stop spring from autowiring OncePerFilter beans.
        // ex: my rateLimitingFilter was being registered even though I had it commented out
        FilterRegistrationBean<ReadCachingFilter> reg = new FilterRegistrationBean<>(filter);
        reg.setEnabled(false);
        return reg;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) {
        return config.getAuthenticationManager();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthFilter jwtAuthFilter) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> {
                    session.sessionCreationPolicy(SessionCreationPolicy.STATELESS);
                })
                .authorizeHttpRequests(auth -> {
                    auth
                            .requestMatchers("/auth/login", "/error", "/actuator/health", "/actuator").permitAll()
                            //.requestMatchers("/tasks/**").hasAuthority("ROLE_ADMIN") // spring adds ROLE_ prefix to roles so best to use authorities instead
                            .requestMatchers(new RegexRequestMatcher(".*/admin(/.*)?$", null)).hasAuthority("ADMIN")
                            .requestMatchers("/actuator/info", "/actuator/metrics", "/actuator/beans").hasAuthority("ADMIN")
                            .anyRequest()
                            .authenticated();
                }).exceptionHandling(exception -> {
                    exception
                            .authenticationEntryPoint((request, response, authException) -> {
                                log.debug("authentication exception: {}", authException);
                                /*Map<String, String> errorMap = new HashMap<>();
                                errorMap.put("error", "unauthorized");
                                errorMap.put("message", "Missing or invalid token");
                                errorMap.put("path", request.getRequestURI());
                                errorMap.put("timestamp", Instant.now().toString());*/
                                //response.sendError(401, errorMap.toString());
                                response.setStatus(HttpStatus.UNAUTHORIZED.value());
                                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                                //response.getWriter().write(errorMap.toString());

                                // gives valid json vs .write() which is just a string
                                ApiError errorMessage = ErrorUtil.generateApiError(request.getRequestURI(), HttpStatus.UNAUTHORIZED.getReasonPhrase(), "Missing or invalid token");
                                objectMapper.writeValue(response.getOutputStream(), errorMessage);
                            })
                            .accessDeniedHandler((request, response, accessDeniedException) -> {
                                //response.sendError(403);
                                log.debug("access exception: {}", accessDeniedException);
                                /*Map<String, String> errorMap = new HashMap<>();
                                errorMap.put("error", "forbidden");
                                errorMap.put("message", "Insufficient privileges");
                                errorMap.put("path", request.getRequestURI());
                                errorMap.put("timestamp", Instant.now().toString());*/
                                //response.sendError(401, errorMap.toString());
                                response.setStatus(HttpStatus.FORBIDDEN.value());
                                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                                //response.getWriter().write(errorMap.toString());

                                // gives valid json vs .write() which is just a string
                                ApiError errorMessage = ErrorUtil.generateApiError(request.getRequestURI(), HttpStatus.FORBIDDEN.getReasonPhrase(), "Insufficient privileges");
                                objectMapper.writeValue(response.getOutputStream(), errorMessage);
                            });
                });

        http.addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        http.addFilterBefore(correlationIdFilter, JwtAuthFilter.class);
        http.addFilterAfter(mdcFilter, CorrelationIdFilter.class);
        http.addFilterAfter(rateLimitFilter, JwtAuthFilter.class);
        http.addFilterAfter(auditFilter, RateLimitFilter.class);
        http.addFilterAfter(idempotencyFilter, AuditFilter.class);
        //http.addFilterAfter(readCachingFilter, IdempotencyFilter.class);
        return http.build();
    }

}
