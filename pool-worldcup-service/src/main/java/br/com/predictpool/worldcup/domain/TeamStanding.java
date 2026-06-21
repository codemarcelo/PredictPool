package br.com.predictpool.worldcup.domain;

public record TeamStanding(
        String team,
        int played,
        int won,
        int drawn,
        int lost,
        int goalsFor,
        int goalsAgainst,
        int points
) {
}
