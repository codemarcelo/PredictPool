package br.com.predictpool.worldcup.dto;

import java.time.LocalDateTime;

public record MatchSyncResponse(
        String competitionId,
        int season,
        String source,
        LocalDateTime syncedAt,
        int matchesUpdated
) {
}
