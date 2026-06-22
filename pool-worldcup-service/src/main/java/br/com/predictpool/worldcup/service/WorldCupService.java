package br.com.predictpool.worldcup.service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import br.com.predictpool.worldcup.client.FootballDataClient;
import br.com.predictpool.worldcup.domain.Match;
import br.com.predictpool.worldcup.domain.MatchStatus;
import br.com.predictpool.worldcup.domain.Standings;
import br.com.predictpool.worldcup.domain.TeamStanding;
import br.com.predictpool.worldcup.dto.MatchResponse;
import br.com.predictpool.worldcup.dto.MatchStatsResponse;
import br.com.predictpool.worldcup.dto.MatchSyncResponse;
import br.com.predictpool.worldcup.dto.MatchesResponse;
import br.com.predictpool.worldcup.dto.StandingsResponse;

@Service
public class WorldCupService {

    private static final Logger log = LoggerFactory.getLogger(WorldCupService.class);

    private static final String COMPETITION_ID = "fifa-world-cup-2026";
    private static final int SEASON = 2026;

    private final WorldCupRepository repository;
    private final FootballDataClient externalProvider;

    public WorldCupService(
            WorldCupRepository repository,
            FootballDataClient externalProvider
    ) {
        this.repository = repository;
        this.externalProvider = externalProvider;
    }

    @jakarta.annotation.PostConstruct
    public void initialize() {
        syncResults();
    }

    public MatchesResponse listMatches() {
        List<Match> matches = repository.findAll().stream()
                .filter(this::isValidMatch)
                .toList();

        log.info("Listando {} partidas carregadas no worldcup-service.", matches.size());

        return new MatchesResponse(
                COMPETITION_ID,
                "FIFA World Cup 2026",
                SEASON,
                matches.stream().map(this::toResponse).toList()
        );
    }

    public MatchResponse getMatch(String id) {
        return toResponse(findMatch(id));
    }

    public MatchResponse getBetEligibility(String id) {
        Match match = findMatch(id);
        return toResponse(match);
    }

    public MatchStatsResponse getMatchStats(String id) {
        Match match = findMatch(id);
        if (match.homeScore() != null) {
            return new MatchStatsResponse(match.id(), List.of(), List.of());
        }
        return new MatchStatsResponse(match.id(), List.of(), List.of());
    }

    public StandingsResponse listStandings() {
        Map<String, List<Match>> matchesByGroup = repository.findAll().stream()
                .filter(Match::hasResult)
                .collect(Collectors.groupingBy(Match::round));

        List<Standings> standings = matchesByGroup.entrySet().stream()
                .map(entry -> new Standings(entry.getKey(), calculateStandings(entry.getValue())))
                .sorted(Comparator.comparing(Standings::group))
                .toList();

        return new StandingsResponse(COMPETITION_ID, SEASON, standings);
    }

    public MatchSyncResponse syncResults() {
        List<Match> externalMatches;

        try {
            externalMatches = externalProvider.fetchMatches();
        } catch (RuntimeException exception) {
            repository.replaceAll(List.of());
            log.error("Falha ao buscar resultados reais na API externa: {}", exception.getMessage());
            return new MatchSyncResponse(COMPETITION_ID, SEASON, "football-data.org", LocalDateTime.now(), 0);
        }

        if (externalMatches == null || externalMatches.isEmpty()) {
            repository.replaceAll(List.of());
            log.warn("Nenhum resultado real retornado pela API externa. Nenhuma partida sera exibida.");
            return new MatchSyncResponse(COMPETITION_ID, SEASON, "football-data.org", LocalDateTime.now(), 0);
        }

        List<Match> validMatches = externalMatches.stream()
                .filter(this::isValidMatch)
                .toList();

        if (validMatches.isEmpty()) {
            repository.replaceAll(List.of());
            log.warn("Nenhum resultado real válido retornado pela API externa. Nenhuma partida sera exibida.");
            return new MatchSyncResponse(COMPETITION_ID, SEASON, "football-data.org", LocalDateTime.now(), 0);
        }

        repository.replaceAll(validMatches);
        log.info("Sincronizacao concluida: {} partidas reais carregadas da API externa.", validMatches.size());

        return new MatchSyncResponse(COMPETITION_ID, SEASON, "football-data.org", LocalDateTime.now(), validMatches.size());
    }

    private boolean isValidMatch(Match match) {
        return match != null
                && match.id() != null && !match.id().isBlank()
                && match.homeTeam() != null && !match.homeTeam().isBlank()
                && match.awayTeam() != null && !match.awayTeam().isBlank()
                && match.kickoffAt() != null
                && match.status() != null;
    }

    private Match findMatch(String id) {
        return Optional.ofNullable(repository.findById(id))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Partida nao encontrada"));
    }

    private MatchResponse toResponse(Match match) {
        if (!isValidMatch(match)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Partida nao encontrada");
        }

        return new MatchResponse(
                match.id(),
                match.competitionId(),
                match.round(),
                match.homeTeam(),
                match.homeTeamCode(),
                match.awayTeam(),
                match.awayTeamCode(),
                match.kickoffAt(),
                match.status(),
                match.homeScore(),
                match.awayScore(),
                match.canAcceptBet(repository.now()),
                match.source(),
                match.lastSyncedAt(),
                List.of(),
                List.of()
        );
    }

    private List<TeamStanding> calculateStandings(List<Match> matches) {
        Map<String, TeamStanding> standings = matches.stream()
                .flatMap(match -> List.of(match.homeTeam(), match.awayTeam()).stream())
                .filter(team -> team != null && !team.isBlank())
                .distinct()
                .collect(Collectors.toMap(Function.identity(), team -> new TeamStanding(team, 0, 0, 0, 0, 0, 0, 0)));

        for (Match match : matches) {
            if (!isValidMatch(match) || match.homeScore() == null || match.awayScore() == null) {
                continue;
            }

            update(match.homeTeam(), match.homeScore(), match.awayScore(), standings);
            update(match.awayTeam(), match.awayScore(), match.homeScore(), standings);
        }

        return standings.values().stream()
                .sorted(Comparator
                        .comparingInt(TeamStanding::points).reversed()
                        .thenComparingInt(TeamStanding::goalsFor).reversed())
                .toList();
    }

    private void update(String team, int goalsFor, int goalsAgainst, Map<String, TeamStanding> standings) {
        TeamStanding current = standings.get(team);
        boolean won = goalsFor > goalsAgainst;
        boolean drawn = goalsFor == goalsAgainst;

        standings.put(team, new TeamStanding(
                current.team(),
                current.played() + 1,
                current.won() + (won ? 1 : 0),
                current.drawn() + (drawn ? 1 : 0),
                current.lost() + (!won && !drawn ? 1 : 0),
                current.goalsFor() + goalsFor,
                current.goalsAgainst() + goalsAgainst,
                current.points() + (won ? 3 : drawn ? 1 : 0)
        ));
    }
}
