package br.com.predictpool.worldcup.dto;

public record PlayerStat(
        String playerName,
        String team,
        int goals
) {
}