package br.com.predictpool.worldcup.dto;

import java.util.List;

public record MatchStatsResponse(
        String matchId,
        List<PlayerStat> topScorers,
        List<PlayerStat> redCards
) {
}