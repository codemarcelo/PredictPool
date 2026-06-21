package br.com.predictpool.bet.domain;

import java.time.LocalDateTime;

public record Bet(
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
