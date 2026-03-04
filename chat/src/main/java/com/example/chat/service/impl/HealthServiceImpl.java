package com.example.chat.service.impl;

import com.example.chat.service.HealthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Map;

@Service
public class HealthServiceImpl implements HealthService {

    private final Environment environment;

    public HealthServiceImpl(Environment env) {
        this.environment = env;
    }

    @Override
    public Map<String, String> checkHealth() {
        return Map.of(
                "status", "OK",
                "profile", Arrays.stream(environment.getActiveProfiles()).reduce("", (a, b) -> a + b+ ",")
        );
    }
}
