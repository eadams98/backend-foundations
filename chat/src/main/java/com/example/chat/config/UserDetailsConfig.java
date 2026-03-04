package com.example.chat.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Configuration
public class UserDetailsConfig {

    public record UserEntry(String password, String... authorities) {}
    public static Map<String, UserEntry> userStore = Map.of(
            "admin", new UserEntry("{noop}password", "ADMIN"),
            "user", new UserEntry("{noop}password", "USER")
    );

    @Bean
    UserDetailsService userDetailsService() {
        // Store raw data, not a mutable UserDetails instance.
        // Spring Security may erase credentials after authentication.
        /*final Map<String, UserEntry> userStore = Map.of(
                "admin", new UserEntry("{noop}password", "ADMIN"),
                "user", new UserEntry("{noop}password", "USER")
        );*/

        log.info("users loaded: {}", userStore.keySet());

        return username -> {
            UserEntry entry = userStore.get(username);
            if (entry == null) {
                throw new UsernameNotFoundException("User not found");
            }

            // Build a fresh UserDetails instance every time
            return User.withUsername(username)
                    .password(entry.password())
                    .authorities(entry.authorities())
                    .build();
        };
    }

}
