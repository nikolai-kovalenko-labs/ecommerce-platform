package com.ecommerce.user.config;

import com.ecommerce.user.domain.Role;
import com.ecommerce.user.domain.User;
import com.ecommerce.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Creates a demo admin on startup so role-protected endpoints can be tried locally. DEV ONLY. */
@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "app.bootstrap-admin.enabled", havingValue = "true")
public class AdminBootstrap implements ApplicationRunner {

    private final UserRepository users;
    private final PasswordEncoder encoder;

    @Value("${app.bootstrap-admin.email}")
    private String email;
    @Value("${app.bootstrap-admin.password}")
    private String password;

    @Override
    public void run(ApplicationArguments args) {
        if (users.existsByEmail(email)) {
            return;
        }
        users.save(User.register(email, encoder.encode(password), "Demo Admin", Set.of(Role.ADMIN, Role.CUSTOMER)));
        log.warn("Bootstrapped demo admin '{}' - disable app.bootstrap-admin.enabled outside local dev", email);
    }
}
