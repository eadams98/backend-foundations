package com.example.chat.controller;

import com.example.chat.service.HealthService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.HashMap;
import java.util.Map;

@SpringBootTest
public class HealthControllerTest {

    @InjectMocks
    private HealthController healthController;

    @Mock
    private HealthService healthService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.initMocks(this);
    }

    @Test
    public void testHealth() {
        Map<String, String> hcServiceResponse = new HashMap<>();
        hcServiceResponse.put("status", "OK");
        ResponseEntity.ok(hcServiceResponse);
        Mockito.when(healthService.checkHealth()).thenReturn(hcServiceResponse);

        ResponseEntity<Map<String, String>> hcResp = healthController.healthCheck();
        Assertions.assertEquals(hcServiceResponse, hcResp.getBody());
        Assertions.assertEquals(HttpStatus.OK, hcResp.getStatusCode());
        //org.assertj.core.api.Assertions.assertThat(hcResp.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

}
