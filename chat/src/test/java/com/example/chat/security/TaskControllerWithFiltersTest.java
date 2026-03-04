package com.example.chat.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.chat.ChatApplication;
import com.example.chat.config.UserDetailsConfig;
import com.example.chat.dto.TaskDTO;
import com.example.chat.security.service.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;

// If you have a JwtService/JwtTokenService in your app, import it:

@SpringBootTest
@AutoConfigureMockMvc // filters ON by default
class SecurityContractTest {

    @TestConfiguration
    static class JacksonTestConfig {
        @Bean
        ObjectMapper objectMapper() {
            return new ObjectMapper();
        }
    }

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JwtService jwtTokenService; // <-- your real token issuer

    @Autowired
    UserDetailsService userDetailsService;



    @Autowired
    ObjectMapper objectMapper;

    // Pick an endpoint that is protected in your real SecurityConfig
    private static final String PROTECTED_URL = "/admin/health"; // adjust to your app
    private static final String TASK_CREATION_URL = "/tasks";

    @Test
    void noToken_shouldBe401or403() throws Exception {
        mockMvc.perform(get(PROTECTED_URL))
                .andExpect(unauthorizedOrForbidden());
    }

    @Test
    void invalidToken_shouldBe401or403() throws Exception {
        mockMvc.perform(get(PROTECTED_URL)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + "definitely-not-a-jwt"))
                .andExpect(unauthorizedOrForbidden());
    }

    @Test
    void validToken_shouldBe200() throws Exception {
        // Mint a token that your JwtAuthFilter accepts.
        // Adapt these args to match your token service API.
        List<SimpleGrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("admin"));
        UserDetails user = new User("admin", null, authorities);
        String token = jwtTokenService.generateToken(user); // or generateToken(user, roles)

        mockMvc.perform(get(PROTECTED_URL)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    public void switchingAuthoritiesWhileTokenIsActiveExpectingFailure() throws Exception {
        UserDetails user = userDetailsService.loadUserByUsername("admin");
        String token = jwtTokenService.generateToken(user);
        UserDetailsConfig.UserEntry adminUserRevoked = new UserDetailsConfig.UserEntry("{noop}password", "USER");

        UserDetailsConfig.userStore.put("admin", adminUserRevoked);

        mockMvc.perform(get(PROTECTED_URL)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(unauthorizedOrForbidden());

        UserDetailsConfig.userStore.put("admin", new UserDetailsConfig.UserEntry("{noop}password", "ADMIN"));
    }

    @Test
    public void cacheResponseReturned() throws Exception {
        UserDetails user = userDetailsService.loadUserByUsername("admin");
        String token = jwtTokenService.generateToken(user);
        String idempotencyKey = "key";

        String title = "test_title";
        TaskDTO taskDTO = new TaskDTO();
        taskDTO.setTitle(title);

        String requestJson = objectMapper.writeValueAsString(taskDTO);

        // 1) First POST: should create + cache the response
        MvcResult first = mockMvc.perform(
                        post(TASK_CREATION_URL)
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                                .header("id_req", idempotencyKey)
                                .contentType(MediaType.APPLICATION_JSON)
                                .accept(MediaType.APPLICATION_JSON)
                                .content(requestJson)
                )
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andReturn();

        // 2) Second POST: should return the cached response
        MvcResult second = mockMvc.perform(
                        post(TASK_CREATION_URL)
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                                .header("id_req", idempotencyKey)
                                .contentType(MediaType.APPLICATION_JSON)
                                .accept(MediaType.APPLICATION_JSON)
                                .content(requestJson)
                )
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andReturn();

        JsonNode firstJson = objectMapper.readTree(first.getResponse().getContentAsString());
        JsonNode secondJson = objectMapper.readTree(second.getResponse().getContentAsString());

        // Service controls id, so compare response-to-response.
        org.junit.jupiter.api.Assertions.assertEquals(firstJson.get("id").asLong(), secondJson.get("id").asLong());
        org.junit.jupiter.api.Assertions.assertEquals(firstJson.get("title").asText(), secondJson.get("title").asText());

        // Optional: also verify the title matches what we sent
        org.junit.jupiter.api.Assertions.assertEquals(title, firstJson.get("title").asText());
    }

    /**
     * Some apps return 401 for missing/invalid token, others 403 depending on how entry points are configured.
     * This keeps the test stable while still enforcing "must not be 200".
     */
    private static org.springframework.test.web.servlet.ResultMatcher unauthorizedOrForbidden() {
        return result -> {
            int s = result.getResponse().getStatus();
            if (s != 401 && s != 403) {
                throw new AssertionError("Expected 401 or 403, got " + s);
            }
        };
    }
}