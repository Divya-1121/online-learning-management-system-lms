package com.lms;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Locale;

/**
 * Creates the first administrator from environment variables. No account or password is hard-coded:
 * if the variables are not set and no admin exists, the application starts with a warning and no users.
 */
@Configuration
class AccountBootstrap {
    private static final Logger log = LoggerFactory.getLogger(AccountBootstrap.class);

    @Bean
    CommandLineRunner bootstrapAdmin(UserRepository users, PasswordEncoder encoder,
                                     @Value("${lms.bootstrap.admin-name:Administrator}") String name,
                                     @Value("${lms.bootstrap.admin-email:}") String email,
                                     @Value("${lms.bootstrap.admin-password:}") String password) {
        return args -> {
            if (!users.findByRole(Role.ADMIN).isEmpty()) return;
            if (email.isBlank() || password.isBlank()) {
                log.warn("No administrator exists. Set LMS_BOOTSTRAP_ADMIN_EMAIL and LMS_BOOTSTRAP_ADMIN_PASSWORD to create one.");
                return;
            }
            String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
            if (!normalizedEmail.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                throw new IllegalStateException("LMS_BOOTSTRAP_ADMIN_EMAIL is not a valid email address");
            }
            if (password.length() < 12) {
                throw new IllegalStateException("LMS_BOOTSTRAP_ADMIN_PASSWORD must contain at least 12 characters");
            }
            users.save(new User(name.trim(), normalizedEmail, encoder.encode(password), Role.ADMIN));
            log.info("Created bootstrap administrator {}", normalizedEmail);
        };
    }
}
