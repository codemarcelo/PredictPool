package br.com.predictpool.worldcup.dto;

import java.util.List;

import br.com.predictpool.worldcup.domain.Standings;

public record StandingsResponse(
        String competitionId,
        int season,
        List<Standings> standings
) {
}
