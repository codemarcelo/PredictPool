package br.com.predictpool.bet.dto;

import java.time.LocalDateTime;

public record BetResponse(
        String id,
        String poolId,
        String userId,
        String matchId,
        String homeTeam,
        String awayTeam,
        int predictedHomeScore,
        int predictedAwayScore,
        LocalDateTime createdAt
) {
}
