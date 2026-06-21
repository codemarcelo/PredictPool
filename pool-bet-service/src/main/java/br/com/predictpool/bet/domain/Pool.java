package br.com.predictpool.bet.domain;

import java.time.LocalDateTime;
import java.util.List;

public record Pool(
        String id,
        String name,
        String createdBy,
        LocalDateTime createdAt
) {
}
