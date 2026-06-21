package br.com.predictpool.worldcup.domain;

import java.util.List;

public record Standings(
        String group,
        List<TeamStanding> teams
) {
}
