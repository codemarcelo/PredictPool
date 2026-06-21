package br.com.predictpool.worldcup.dto;

import java.time.LocalDateTime;

import br.com.predictpool.worldcup.domain.MatchStatus;

public record MatchResponse(
        String id,
        String competitionId,
        String round,
        String homeTeam,
        String awayTeam,
        LocalDateTime kickoffAt,
        MatchStatus status,
        Integer homeScore,
        Integer awayScore,
        boolean acceptsBets,
        String source,
        LocalDateTime lastSyncedAt
) {
}
