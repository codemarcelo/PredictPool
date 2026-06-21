package br.com.predictpool.auth.domain;

public record User(
        String id,
        String name,
        String email,
        String encodedPassword
) {
}
