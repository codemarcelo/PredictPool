package br.com.predictpool.worldcup.domain;

import java.time.LocalDateTime;
import java.util.List;

public record Match(
        String id,
        String competitionId,
        String round,
        String homeTeam,
        String homeTeamCode,
        String awayTeam,
        String awayTeamCode,
        LocalDateTime kickoffAt,
        MatchStatus status,
        Integer homeScore,
        Integer awayScore,
        String source,
        LocalDateTime lastSyncedAt
) {
    public boolean canAcceptBet(LocalDateTime now) {
        return status == MatchStatus.SCHEDULED && kickoffAt.isAfter(now);
    }

    public boolean hasResult() {
        return status == MatchStatus.FINISHED && homeScore != null && awayScore != null;
    }

    public Match withResult(MatchStatus newStatus, Integer newHomeScore, Integer newAwayScore, String newSource, LocalDateTime syncedAt) {
        return new Match(
                id,
                competitionId,
                round,
                homeTeam,
                homeTeamCode,
                awayTeam,
                awayTeamCode,
                kickoffAt,
                newStatus,
                newHomeScore,
                newAwayScore,
                newSource,
                syncedAt
        );
    }
}
