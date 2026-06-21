package br.com.predictpool.bet.dto;

import java.time.LocalDateTime;

public record PoolResponse(
        String id,
        String name,
        String createdBy,
        LocalDateTime createdAt
) {
}
