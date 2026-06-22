package br.com.predictpool.auth.config;

import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import br.com.predictpool.auth.domain.User;
import br.com.predictpool.auth.domain.UserRepository;
import jakarta.annotation.PostConstruct;

@Component
public class TestUserConfig {

    private static final String EMAIL = "teste@predictpool.com";
    private static final String PASSWORD = "Predict@2026";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public TestUserConfig(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostConstruct
    public void createTestUser() {
        if (userRepository.findByEmail(EMAIL).isPresent()) {
            return;
        }

        userRepository.save(new User(
                UUID.randomUUID().toString(),
                "Usuario Teste",
                EMAIL,
                passwordEncoder.encode(PASSWORD)
        ));
    }
}
