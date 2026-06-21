package br.com.predictpool.worldcup.service;

import java.time.LocalDateTime;
import java.time.Month;
import java.util.List;

import org.springframework.stereotype.Service;

import br.com.predictpool.worldcup.config.WorldCupExternalProperties;
import br.com.predictpool.worldcup.domain.Match;
import br.com.predictpool.worldcup.domain.MatchStatus;

@Service
public class SeedWorldCupResultProvider implements WorldCupResultProvider {

    @Override
    public List<Match> fetchMatches() {
        LocalDateTime syncedAt = LocalDateTime.of(2026, Month.JUNE, 17, 20, 0);

        return List.of(
                match("m001", "Grupo A", "Estados Unidos", "México", LocalDateTime.of(2026, Month.JUNE, 11, 15, 0), MatchStatus.FINISHED, 2, 1),
                match("m002", "Grupo A", "Canadá", "Marrocos", LocalDateTime.of(2026, Month.JUNE, 12, 18, 0), MatchStatus.FINISHED, 0, 1),
                match("m003", "Grupo B", "Argentina", "Japão", LocalDateTime.of(2026, Month.JUNE, 13, 21, 0), MatchStatus.FINISHED, 3, 1),
                match("m004", "Grupo B", "Austrália", "Egito", LocalDateTime.of(2026, Month.JUNE, 14, 16, 0), MatchStatus.FINISHED, 1, 1),
                match("m005", "Grupo C", "Brasil", "Colômbia", LocalDateTime.of(2026, Month.JUNE, 15, 21, 0), MatchStatus.FINISHED, 2, 0),
                match("m006", "Grupo C", "Espanha", "Nigéria", LocalDateTime.of(2026, Month.JUNE, 16, 18, 0), MatchStatus.FINISHED, 2, 2),
                match("m007", "Grupo D", "França", "Alemanha", LocalDateTime.of(2026, Month.JUNE, 17, 21, 0), MatchStatus.IN_PLAY, 1, 1),
                match("m008", "Grupo D", "Portugal", "Inglaterra", LocalDateTime.of(2026, Month.JUNE, 18, 21, 0), MatchStatus.SCHEDULED, null, null),
                match("m009", "Grupo A", "Estados Unidos", "Canadá", LocalDateTime.of(2026, Month.JUNE, 19, 19, 0), MatchStatus.SCHEDULED, null, null),
                match("m010", "Grupo A", "México", "Marrocos", LocalDateTime.of(2026, Month.JUNE, 19, 22, 0), MatchStatus.SCHEDULED, null, null),
                match("m011", "Grupo B", "Argentina", "Austrália", LocalDateTime.of(2026, Month.JUNE, 20, 19, 0), MatchStatus.SCHEDULED, null, null),
                match("m012", "Grupo B", "Japão", "Egito", LocalDateTime.of(2026, Month.JUNE, 20, 22, 0), MatchStatus.SCHEDULED, null, null),
                match("m013", "Grupo C", "Brasil", "Espanha", LocalDateTime.of(2026, Month.JUNE, 21, 21, 0), MatchStatus.SCHEDULED, null, null),
                match("m014", "Grupo C", "Colômbia", "Nigéria", LocalDateTime.of(2026, Month.JUNE, 22, 18, 0), MatchStatus.SCHEDULED, null, null),
                match("m015", "Grupo D", "França", "Portugal", LocalDateTime.of(2026, Month.JUNE, 23, 21, 0), MatchStatus.SCHEDULED, null, null),
                match("m016", "Grupo D", "Alemanha", "Inglaterra", LocalDateTime.of(2026, Month.JUNE, 24, 21, 0), MatchStatus.SCHEDULED, null, null)
        ).stream()
                .map(match -> new Match(
                        match.id(),
                        match.competitionId(),
                        match.round(),
                        match.homeTeam(),
                        match.awayTeam(),
                        match.kickoffAt(),
                        match.status(),
                        match.homeScore(),
                        match.awayScore(),
                        "seed",
                        syncedAt
                ))
                .toList();
    }

    private Match match(
            String id,
            String round,
            String homeTeam,
            String awayTeam,
            LocalDateTime kickoffAt,
            MatchStatus status,
            Integer homeScore,
            Integer awayScore
    ) {
        return new Match(id, "fifa-world-cup-2026", round, homeTeam, awayTeam, kickoffAt, status, homeScore, awayScore, "seed", null);
    }
}
