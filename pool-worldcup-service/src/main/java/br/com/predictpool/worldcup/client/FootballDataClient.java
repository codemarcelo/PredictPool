package br.com.predictpool.worldcup.client;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;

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

        String endpoint = "/competitions/" + properties.competitionCode() + "/matches";
        log.info("Buscando resultados reais da Copa do Mundo 2026 na API externa: {}{}", properties.baseUrl(), endpoint);

        List<Match> matches = webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/competitions/{competitionCode}/matches")
                        .build(properties.competitionCode()))
                .header("X-Auth-Token", properties.apiToken())
                .retrieve()
                .bodyToMono(FootballDataMatchesResponse.class)
                .map(response -> response.matches().stream()
                        .map(this::toMatch)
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
        return new Match(
                match.id().toString(),
                "fifa-world-cup-2026",
                match.stage(),
                match.homeTeam().name(),
                match.awayTeam().name(),
                LocalDateTime.from(OffsetDateTime.parse(match.utcDate()).toLocalDateTime()),
                toStatus(match.status()),
                score(match.scores().fullTime().home()),
                score(match.scores().fullTime().away()),
                "football-data.org",
                LocalDateTime.now()
        );
    }

    private MatchStatus toStatus(String status) {
        return switch (status) {
            case "FINISHED" -> MatchStatus.FINISHED;
            case "IN_PLAY", "TIMED", "PAUSED" -> MatchStatus.IN_PLAY;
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
        FootballDataScore scores
) {
}

record FootballDataTeam(String name) {
}

record FootballDataScore(FootballDataFullTime fullTime) {
}

record FootballDataFullTime(Integer home, Integer away) {
}
