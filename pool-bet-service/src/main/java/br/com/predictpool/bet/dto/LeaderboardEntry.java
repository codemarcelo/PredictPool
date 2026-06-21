package br.com.predictpool.bet.dto;

import java.util.List;

public record LeaderboardEntry(
        String userId,
        int points,
        int exactResults,
        int correctTrends,
        List<BetResponse> bets
) {
}
