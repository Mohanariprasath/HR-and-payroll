package com.workpulse.erp.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Ensures a default administrator account exists on fresh installations
 * so an operator can immediately log in and provision warehouses, products, and staff.
 */
@Component
public class DefaultAdminSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DefaultAdminSeeder.class);
    private static final String DEFAULT_ADMIN_EMAIL = "admin@workpulse.local";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DefaultAdminSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (userRepository.existsByEmailIgnoreCase(DEFAULT_ADMIN_EMAIL)) {
            return;
        }

        User admin = new User(
                "System Administrator",
                DEFAULT_ADMIN_EMAIL,
                passwordEncoder.encode("Admin@123"),
                Role.ADMIN
        );
        userRepository.save(admin);
        log.info("Seeded default ERP administrator account: {}", DEFAULT_ADMIN_EMAIL);
    }
}
