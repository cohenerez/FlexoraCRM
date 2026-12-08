package com.flexora.backend.configuration;

import java.security.SecureRandom;
import java.util.Base64;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.flexora.backend.model.AppUser;
import com.flexora.backend.model.Role;
import com.flexora.backend.repository.AppUserRepository;

/**
 * Creates the two accounts the system ships with: one ADMIN (the business owner)
 * and one OPERATOR (day to day staff). Runs only while the user table is empty.
 *
 * Passwords come from APP_ADMIN_PASSWORD / APP_OPERATOR_PASSWORD. If one is not
 * supplied a random password is generated and logged once, so a development start
 * still works and no fixed default password ever ships.
 */
@Component
@Order(1)
public class UserSeeder implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(UserSeeder.class);

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.username:admin}")
    private String adminUsername;

    @Value("${app.admin.password:}")
    private String adminPassword;

    @Value("${app.operator.username:operator}")
    private String operatorUsername;

    @Value("${app.operator.password:}")
    private String operatorPassword;

    public UserSeeder(AppUserRepository appUserRepository, PasswordEncoder passwordEncoder) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (appUserRepository.count() > 0) {
            return;
        }
        seed(adminUsername, adminPassword, Role.ADMIN, "Administrator", "APP_ADMIN_PASSWORD");
        seed(operatorUsername, operatorPassword, Role.OPERATOR, "Operator", "APP_OPERATOR_PASSWORD");
    }

    private void seed(String username, String configuredPassword, Role role, String displayName, String envName) {
        String password = configuredPassword;
        boolean generated = false;
        if (password == null || password.isBlank()) {
            byte[] bytes = new byte[18];
            new SecureRandom().nextBytes(bytes);
            password = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            generated = true;
        }

        AppUser user = new AppUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setDisplayName(displayName);
        user.setRole(role);
        user.setEnabled(true);
        appUserRepository.save(user);

        if (generated) {
            logger.warn("Created {} user '{}' with a generated password: {}", role, username, password);
            logger.warn("Set {} and restart before this reaches any shared environment.", envName);
        } else {
            logger.info("Created {} user '{}' from {}.", role, username, envName);
        }
    }
}
