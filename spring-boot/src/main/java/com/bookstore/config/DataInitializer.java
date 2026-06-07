package com.bookstore.config;

import com.bookstore.entity.User;
import com.bookstore.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;


@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Autowired
    private UserRepository userRepository;

    @Override
    public void run(String... args) {
        seedUser("admin_user", "admin123", "ROLE_ADMIN");
        seedUser("regular_user", "user123",  "ROLE_USER");
    }

    private void seedUser(String username, String plainPassword, String role) {
        if (userRepository.findByUsername(username).isPresent()) {
            log.info("User '{}' already exists — skipping seed.", username);
            return;
        }
        User user = User.builder()
                .username(username)
                .password(plainPassword)
                .role(role)
                .build();
        userRepository.save(user);
        log.info("Seeded user '{}' with role '{}'.", username, role);
    }
}
