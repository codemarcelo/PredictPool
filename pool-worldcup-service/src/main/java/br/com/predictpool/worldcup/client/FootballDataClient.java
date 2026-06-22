package br.com.predictpool.worldcup.client;

import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import br.com.predictpool.worldcup.config.WorldCupExternalProperties;
import br.com.predictpool.worldcup.domain.Match;
import br.com.predictpool.worldcup.domain.MatchStatus;
import br.com.predictpool.worldcup.service.WorldCupResultProvider;

@Component
public class FootballDataClient implements WorldCupResultProvider {

    private static final Logger log = LoggerFactory.getLogger(FootballDataClient.class);

    private final WorldCupExternalProperties properties;
    private final WebClient webClient;

    public FootballDataClient(WorldCupExternalProperties properties, WebClient.Builder webClientBuilder) {
        this.properties = properties;
        this.webClient = webClientBuilder.baseUrl(properties.baseUrl()).build();
    }

    @Override
    public List<Match> fetchMatches() {
        if (!properties.enabled()) {
            log.warn("API externa de resultados desativada. worldcup.external.enabled=false");
            return List.of();
        }

        if (properties.apiToken() == null || properties.apiToken().isBlank()) {
            log.warn("API externa de resultados ativada, mas FOOTBALL_DATA_API_TOKEN está vazio. Resultados reais não serão buscados.");
            return List.of();
        }

        String endpoint = "/competitions/" + properties.competitionCode() + "/matches?season=" + properties.season();
        log.info("Buscando resultados reais da Copa do Mundo 2026 na API externa: {}{}", properties.baseUrl(), endpoint);

        List<Match> matches = webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/competitions/{competitionCode}/matches")
                        .queryParam("season", properties.season())
                        .build(properties.competitionCode()))
                .header("X-Auth-Token", properties.apiToken())
                .retrieve()
                .bodyToMono(FootballDataMatchesResponse.class)
                .map(response -> safeMatches(response).stream()
                        .map(this::toMatch)
                        .filter(Objects::nonNull)
                        .toList())
                .block();

        if (matches == null || matches.isEmpty()) {
            log.warn("API externa retornou sem partidas para a Copa do Mundo 2026.");
            return List.of();
        }

        log.info("API externa retornou {} partidas reais da Copa do Mundo 2026.", matches.size());
        matches.forEach(match -> log.info(
                "Partida externa: {} | {} {} x {} {} | status={}",
                match.id(),
                match.homeTeam(),
                match.homeScore() == null ? "-" : match.homeScore(),
                match.awayScore() == null ? "-" : match.awayScore(),
                match.awayTeam(),
                match.status()
        ));

        return matches;
    }

    private Match toMatch(FootballDataMatchResponse match) {
        if (match == null || match.id() == null) {
            return null;
        }

        String id = match.id().toString();
        LocalDateTime kickoffAt = parseKickoffAt(id, match.utcDate());
        if (kickoffAt == null) {
            return null;
        }

        FootballDataFullTime fullTime = match.score() == null ? null : match.score().fullTime();

        return new Match(
                id,
                "fifa-world-cup-2026",
                match.stage(),
                teamName(match.homeTeam()),
                match.homeTeam() != null ? match.homeTeam().countryCode() : null,
                teamName(match.awayTeam()),
                match.awayTeam() != null ? match.awayTeam().countryCode() : null,
                kickoffAt,
                toStatus(match.status()),
                score(fullTime == null ? null : fullTime.home()),
                score(fullTime == null ? null : fullTime.away()),
                "football-data.org",
                LocalDateTime.now()
        );
    }

    private LocalDateTime parseKickoffAt(String id, String utcDate) {
        if (utcDate == null || utcDate.isBlank()) {
            log.warn("Partida externa {} possui data ausente. Registro ignorado.", id);
            return null;
        }

        try {
            return LocalDateTime.from(OffsetDateTime.parse(utcDate).toLocalDateTime());
        } catch (DateTimeException exception) {
            log.warn("Partida externa {} possui data inválida: {}. Registro ignorado.", id, utcDate);
            return null;
        }
    }

    private List<FootballDataMatchResponse> safeMatches(FootballDataMatchesResponse response) {
        return response == null || response.matches() == null ? List.of() : response.matches().stream()
                .filter(Objects::nonNull)
                .toList();
    }

    private String teamName(FootballDataTeam team) {
        return team == null || team.name() == null || team.name().isBlank() ? "A definir" : team.name();
    }

    private MatchStatus toStatus(String status) {
        if (status == null) {
            return MatchStatus.SCHEDULED;
        }

        return switch (status) {
            case "FINISHED", "AWARDED" -> MatchStatus.FINISHED;
            case "IN_PLAY", "PAUSED", "SUSPENDED" -> MatchStatus.IN_PLAY;
            case "POSTPONED" -> MatchStatus.POSTPONED;
            case "CANCELED" -> MatchStatus.CANCELED;
            default -> MatchStatus.SCHEDULED;
        };
    }

    private Integer score(Integer value) {
        return value == null ? null : value;
    }
}

record FootballDataMatchesResponse(List<FootballDataMatchResponse> matches) {
}

record FootballDataMatchResponse(
        Long id,
        String utcDate,
        String status,
        String stage,
        FootballDataTeam homeTeam,
        FootballDataTeam awayTeam,
        FootballDataScore score
) {
}

record FootballDataTeam(String name, String code) {
    String countryCode() {
        if (code != null && !code.isBlank()) {
            return code.toUpperCase();
        }
        return null;
    }
}

record FootballDataScore(FootballDataFullTime fullTime) {
}

record FootballDataFullTime(Integer home, Integer away) {
}
