package com.yash.tracker;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

@Configuration
@Controller
public class CloudSecurity {
    private final JdbcTemplate db;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final String ownerHash;
    private final String page;
    private final boolean mysql;

    public CloudSecurity(JdbcTemplate db, @Value("${POCKET_PASSWORD}") String password) throws IOException {
        if (password.isBlank() || password.length() < 16) throw new IllegalArgumentException("Set POCKET_PASSWORD");
        this.db = db;
        mysql = Boolean.TRUE.equals(db.execute((ConnectionCallback<Boolean>) connection ->
            "MySQL".equalsIgnoreCase(connection.getMetaData().getDatabaseProductName())));
        ownerHash = encoder.encode(password);
        page = new ClassPathResource("entry.html").getContentAsString(StandardCharsets.UTF_8);
    }

    @Bean
    UserDetailsService accounts() {
        return input -> {
            String name = input.strip().toLowerCase(Locale.ROOT);
            String hash = name.equals("yash") ? ownerHash :
                db.queryForObject("SELECT MAX(password_hash) FROM accounts WHERE username=?", String.class, name);
            if (hash == null) throw new UsernameNotFoundException("Invalid credentials");
            return User.withUsername(name).password("{bcrypt}" + hash).roles("USER").build();
        };
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/health", "/login", "/register").permitAll()
                .anyRequest().authenticated())
            .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/", true)
                .failureUrl("/login?error").permitAll())
            .logout(logout -> logout.logoutSuccessUrl("/login?logout"))
            .build();
    }

    @GetMapping(value={"/login", "/register"}, produces="text/html;charset=UTF-8")
    @ResponseBody
    public String entry(CsrfToken token) {
        String notice = mysql ? "Your expenses and budgets are saved in MySQL."
                : "Demo mode · New accounts and expenses disappear when the server restarts. Use sample data only.";
        return page.replace("{{csrf}}", token.getToken()).replace("{{storage}}", notice);
    }

    @PostMapping("/register")
    public String register(@RequestParam String username, @RequestParam String password,
                           @RequestParam String confirm) {
        String name = username.strip().toLowerCase(Locale.ROOT);
        if (!name.matches("[a-z0-9_]{3,32}") || name.equals("yash")) return "redirect:/register?name";
        if (password.isBlank() || password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72)
            return "redirect:/register?length";
        if (!confirm.equals(password)) return "redirect:/register?match";
        try {
            db.update("INSERT INTO accounts(username,password_hash) VALUES (?,?)", name, encoder.encode(password));
        } catch (DuplicateKeyException ex) {
            return "redirect:/register?name";
        }
        return "redirect:/login?created";
    }

    @GetMapping("/health") @ResponseBody
    public String health() {
        db.queryForObject("SELECT 1", Integer.class);
        return "OK";
    }

    @GetMapping("/storage") @ResponseBody
    public Map<String, Boolean> storage() {
        return Map.of("mysql", mysql);
    }

    @GetMapping("/session-token") @ResponseBody
    public Map<String,String> token(CsrfToken csrf) {
        return Map.of("header", csrf.getHeaderName(), "value", csrf.getToken());
    }
}
