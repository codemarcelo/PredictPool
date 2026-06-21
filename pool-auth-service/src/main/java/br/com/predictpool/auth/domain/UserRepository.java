package br.com.predictpool.auth.domain;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Repository;

@Repository
public class UserRepository {

    private final Map<String, User> usersByEmail = new ConcurrentHashMap<>();

    public Optional<User> findByEmail(String email) {
        return Optional.ofNullable(usersByEmail.get(normalize(email)));
    }

    public User save(User user) {
        usersByEmail.put(normalize(user.email()), user);
        return user;
    }

    private String normalize(String email) {
        return email == null ? "" : email.toLowerCase();
    }
}
