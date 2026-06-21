package br.com.predictpool.worldcup.dto;

import java.util.List;

public record MatchesResponse(
        String competitionId,
        String competitionName,
        int season,
        List<MatchResponse> matches
) {
}
