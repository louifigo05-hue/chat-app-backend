package com.mercure.utils;

import com.mercure.entity.UserEntity;
import com.mercure.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
public class DbInit implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DbInit.class);

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;

    public DbInit(UserService userService, PasswordEncoder passwordEncoder) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (userService.findAll().isEmpty()) {
            List<String> names = Arrays.asList("Thibaut", "Mark", "John", "Luke", "Steve");
            names.forEach(val -> {
                UserEntity user = new UserEntity();
                user.setFirstName(val);
                user.setLastName("Doe" + val.toLowerCase());
                user.setPassword(passwordEncoder.encode("root")); // demo password
                user.setMail(val.toLowerCase() + "@fastlitemessage.com");
                user.setEnabled(true);
                user.setCredentialsNonExpired(true);
                user.setAccountNonLocked(true);
                user.setAccountNonExpired(true);
                user.setWsToken(UUID.randomUUID().toString());
                user.setRole(1); // Consider using enum instead of int
                userService.save(user);
            });
            log.info("User table was empty, demo data created.");
        } else {
            log.info("User table already has data, skipping init step.");
        }
    }
}
