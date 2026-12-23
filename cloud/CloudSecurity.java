package com.yash.tracker;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// Included only in the hosted Docker build.
@Configuration
@RestController
public class CloudSecurity {
    @Bean
    InMemoryUserDetailsManager users(@Value("${POCKET_PASSWORD}") String password) {
        if (password.isBlank() || password.length() < 16) {
            throw new IllegalArgumentException("Set a strong POCKET_PASSWORD of at least 16 characters");
        }
        String hash = new BCryptPasswordEncoder().encode(password);
        return new InMemoryUserDetailsManager(
            User.withUsername("yash").password("{bcrypt}" + hash).roles("USER").build()
        );
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/health").permitAll()
                .anyRequest().authenticated())
            .formLogin(form -> form.defaultSuccessUrl("/", true).permitAll())
            .logout(logout -> logout.logoutSuccessUrl("/login?logout"))
            .build();
    }

    @GetMapping("/health")
    public String health() {
        return "OK";
    }

    @GetMapping("/session-token")
    public Map<String, String> token(CsrfToken csrf) {
        return Map.of("header", csrf.getHeaderName(), "value", csrf.getToken());
    }
}
