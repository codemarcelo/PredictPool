package br.com.predictpool.auth.dto;

public record AuthResponse(
        String userId,
        String name,
        String email,
        String token
) {
}
