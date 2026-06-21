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
import br.com.predictpool.worldcup.dto.MatchSyncResponse;
import br.com.predictpool.worldcup.dto.MatchesResponse;
import br.com.predictpool.worldcup.dto.StandingsResponse;

@Service
public class WorldCupService {

    private static final Logger log = LoggerFactory.getLogger(WorldCupService.class);

    private static final String COMPETITION_ID = "fifa-world-cup-2026";
    private static final int SEASON = 2026;

    private final WorldCupRepository repository;
    private final SeedWorldCupResultProvider seedProvider;
    private final FootballDataClient externalProvider;

    public WorldCupService(
            WorldCupRepository repository,
            SeedWorldCupResultProvider seedProvider,
            FootballDataClient externalProvider
    ) {
        this.repository = repository;
        this.seedProvider = seedProvider;
        this.externalProvider = externalProvider;
    }

    @jakarta.annotation.PostConstruct
    public void initialize() {
        repository.replaceWithSeed(seedProvider.fetchMatches());
        log.info("Dados locais iniciais carregados. Eles só devem ser usados como fallback quando a API externa não retornar partidas reais.");
        syncResults();
    }

    public MatchesResponse listMatches() {
        return new MatchesResponse(
                COMPETITION_ID,
                "FIFA World Cup 2026",
                SEASON,
                repository.findAll().stream().map(this::toResponse).toList()
        );
    }

    public MatchResponse getMatch(String id) {
        return toResponse(findMatch(id));
    }

    public MatchResponse getBetEligibility(String id) {
        Match match = findMatch(id);
        return toResponse(match);
    }

    public StandingsResponse listStandings() {
        Map<String, List<Match>> matchesByGroup = repository.findAll().stream()
                .filter(match -> match.status() == MatchStatus.FINISHED)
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
            log.error("Falha ao buscar resultados reais na API externa: {}", exception.getMessage());
            return new MatchSyncResponse(COMPETITION_ID, SEASON, "football-data.org", LocalDateTime.now(), 0);
        }

        if (externalMatches == null || externalMatches.isEmpty()) {
            log.warn("Nenhum resultado real retornado pela API externa. Os dados atuais continuam usando o fallback local.");
            return new MatchSyncResponse(COMPETITION_ID, SEASON, "football-data.org", LocalDateTime.now(), 0);
        }

        int updated = 0;
        int received = externalMatches.size();
        for (Match externalMatch : externalMatches) {
            Match current = repository.findById(externalMatch.id());
            if (current != null && current.status() != MatchStatus.FINISHED && externalMatch.hasResult()) {
                repository.saveAll(List.of(externalMatch));
                updated++;
            }
        }

        if (updated == 0) {
            log.warn("API externa retornou {} partidas, mas nenhuma partida local foi atualizada. Verifique ids, competição e status das partidas.", received);
        } else {
            log.info("Sincronização concluída: {} partidas atualizadas com resultados reais.", updated);
        }

        return new MatchSyncResponse(COMPETITION_ID, SEASON, "football-data.org", LocalDateTime.now(), updated);
    }

    private Match findMatch(String id) {
        return Optional.ofNullable(repository.findById(id))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Partida não encontrada"));
    }

    private MatchResponse toResponse(Match match) {
        return new MatchResponse(
                match.id(),
                match.competitionId(),
                match.round(),
                match.homeTeam(),
                match.awayTeam(),
                match.kickoffAt(),
                match.status(),
                match.homeScore(),
                match.awayScore(),
                match.canAcceptBet(repository.now()),
                match.source(),
                match.lastSyncedAt()
        );
    }

    private List<TeamStanding> calculateStandings(List<Match> matches) {
        Map<String, TeamStanding> standings = matches.stream()
                .flatMap(match -> List.of(match.homeTeam(), match.awayTeam()).stream())
                .distinct()
                .collect(Collectors.toMap(Function.identity(), team -> new TeamStanding(team, 0, 0, 0, 0, 0, 0, 0)));

        for (Match match : matches) {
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
