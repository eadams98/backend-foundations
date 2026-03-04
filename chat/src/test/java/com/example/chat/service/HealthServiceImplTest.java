package com.example.chat.service;

import com.example.chat.service.impl.HealthServiceImpl;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;

import java.util.Map;

@SpringBootTest
public class HealthServiceImplTest {

    @InjectMocks
    HealthServiceImpl healthService;

    @Mock
    private Environment environment;

    @BeforeEach
    public void setup() {
        MockitoAnnotations.initMocks(this);
    }

    @Test
    public void testHealth() {
        final String ACTIVE_PROFILES = "dev";
        final String STATUS = "OK";
        Mockito.when(environment.getProperty("spring.profiles.active")).thenReturn(ACTIVE_PROFILES);
        Mockito.when(environment.getActiveProfiles()).thenReturn(new String[]{ACTIVE_PROFILES});

        Map<String, String> healthCheckResponse = healthService.checkHealth();
        String status = healthCheckResponse.get("status");
        String profiles = healthCheckResponse.get("profile");
        Assertions.assertEquals(STATUS, status);
        Assertions.assertEquals(ACTIVE_PROFILES+",", profiles);
    }

}
