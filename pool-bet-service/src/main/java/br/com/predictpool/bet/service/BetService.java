package br.com.predictpool.bet.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import br.com.predictpool.bet.domain.Bet;
import br.com.predictpool.bet.domain.Pool;
import br.com.predictpool.bet.domain.PoolRepository;
import br.com.predictpool.bet.dto.BetRequest;
import br.com.predictpool.bet.dto.BetResponse;
import br.com.predictpool.bet.dto.LeaderboardEntry;
import br.com.predictpool.bet.dto.PoolResponse;
import br.com.predictpool.bet.dto.PoolSummaryResponse;

@Service
public class BetService {

    private final PoolRepository repository;
    private final WorldCupClient worldCupClient;

    public BetService(PoolRepository repository, WorldCupClient worldCupClient) {
        this.repository = repository;
        this.worldCupClient = worldCupClient;
    }

    public PoolResponse createPool(String name, String userId) {
        Pool pool = new Pool(
                UUID.randomUUID().toString(),
                name,
                userId,
                LocalDateTime.now()
        );

        return toPoolResponse(repository.save(pool));
    }

    public List<PoolResponse> listPools(String userId) {
        return repository.findAll().stream()
                .filter(pool -> pool.createdBy().equals(userId))
                .map(this::toPoolResponse)
                .toList();
    }

    public PoolResponse getPool(String id, String userId) {
        Pool pool = findPool(id);
        ensureMember(pool, userId);
        return toPoolResponse(pool);
    }

    public BetResponse createBet(String poolId, String matchId, BetRequest request, String userId) {
        Pool pool = findPool(poolId);
        ensureMember(pool, userId);

        if (repository.findByPoolAndUserAndMatch(poolId, userId, matchId) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Aposta já criada para esta partida");
        }

        WorldCupMatch eligibility = validateEligibleMatch(matchId);
        validateScores(request);

        Bet bet = new Bet(
                UUID.randomUUID().toString(),
                poolId,
                userId,
                matchId,
                eligibility.homeTeam(),
                eligibility.awayTeam(),
                request.homeScore(),
                request.awayScore(),
                LocalDateTime.now()
        );

        return toBetResponse(repository.save(bet));
    }

    public BetResponse replaceBet(String poolId, String matchId, BetRequest request, String userId) {
        Pool pool = findPool(poolId);
        ensureMember(pool, userId);
        validateScores(request);

        Bet existing = repository.findByPoolAndUserAndMatch(poolId, userId, matchId);
        if (existing == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Aposta não encontrada");
        }

        WorldCupMatch eligibility = validateEligibleMatch(matchId);

        Bet updated = new Bet(
                existing.id(),
                poolId,
                userId,
                matchId,
                eligibility.homeTeam(),
                eligibility.awayTeam(),
                request.homeScore(),
                request.awayScore(),
                LocalDateTime.now()
        );

        return toBetResponse(repository.save(updated));
    }

    public void deleteBet(String poolId, String matchId, String userId) {
        Pool pool = findPool(poolId);
        ensureMember(pool, userId);

        Bet existing = repository.findByPoolAndUserAndMatch(poolId, userId, matchId);
        if (existing == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Aposta não encontrada");
        }

        WorldCupMatch match = worldCupClient.match(matchId);
        if (!"SCHEDULED".equals(match.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Não é possível remover aposta de partida iniciada ou encerrada");
        }

        repository.delete(existing);
    }

    public List<BetResponse> listBets(String poolId, String userId) {
        Pool pool = findPool(poolId);
        ensureMember(pool, userId);

        return repository.findByPool(poolId).stream()
                .filter(bet -> bet.userId().equals(userId))
                .map(this::toBetResponse)
                .toList();
    }

    public PoolSummaryResponse summary(String poolId, String userId) {
        Pool pool = findPool(poolId);
        ensureMember(pool, userId);

        List<Bet> bets = repository.findByPool(poolId);
        int finished = 0;
        int pending = 0;

        for (Bet bet : bets) {
            WorldCupMatch match = worldCupClient.match(bet.matchId());
            if ("FINISHED".equals(match.status())) {
                finished++;
            } else {
                pending++;
            }
        }

        return new PoolSummaryResponse(poolId, pool.name(), bets.size(), finished, pending);
    }

    public List<LeaderboardEntry> leaderboard(String poolId, String userId) {
        Pool pool = findPool(poolId);
        ensureMember(pool, userId);

        Map<String, Score> scores = new HashMap<>();

        for (Bet bet : repository.findByPool(poolId)) {
            Score score = scores.computeIfAbsent(bet.userId(), ignored -> new Score(bet.userId()));
            WorldCupMatch match = worldCupClient.match(bet.matchId());

            if ("FINISHED".equals(match.status()) && match.homeScore() != null && match.awayScore() != null) {
                if (bet.predictedHomeScore() == match.homeScore() && bet.predictedAwayScore() == match.awayScore()) {
                    score.points += 10;
                    score.exactResults++;
                } else if (winner(bet.predictedHomeScore(), bet.predictedAwayScore()) == winner(match.homeScore(), match.awayScore())) {
                    score.points += 5;
                    score.correctTrends++;
                }
            }

            score.bets.add(toBetResponse(bet));
        }

        return scores.values().stream()
                .map(score -> new LeaderboardEntry(
                        score.userId,
                        score.points,
                        score.exactResults,
                        score.correctTrends,
                        score.bets
                ))
                .sorted(Comparator
                        .comparingInt(LeaderboardEntry::points).reversed()
                        .thenComparingInt(LeaderboardEntry::exactResults).reversed())
                .toList();
    }

    private WorldCupMatch validateEligibleMatch(String matchId) {
        WorldCupMatch match = worldCupClient.betEligibility(matchId);
        if (match == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Partida não encontrada");
        }
        if (!match.acceptsBets()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Não é possível apostar em partida iniciada ou encerrada");
        }
        return match;
    }

    private void validateScores(BetRequest request) {
        if (request.homeScore() < 0 || request.awayScore() < 0 || request.homeScore() > 30 || request.awayScore() > 30) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Placar deve estar entre 0 e 30 gols");
        }
    }

    private Pool findPool(String id) {
        Pool pool = repository.findById(id);
        if (pool == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Bolão não encontrado");
        }
        return pool;
    }

    private void ensureMember(Pool pool, String userId) {
        if (!pool.createdBy().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Usuário não participa deste bolão");
        }
    }

    private PoolResponse toPoolResponse(Pool pool) {
        return new PoolResponse(pool.id(), pool.name(), pool.createdBy(), pool.createdAt());
    }

    private BetResponse toBetResponse(Bet bet) {
        return new BetResponse(
                bet.id(),
                bet.poolId(),
                bet.userId(),
                bet.matchId(),
                bet.homeTeam(),
                bet.awayTeam(),
                bet.predictedHomeScore(),
                bet.predictedAwayScore(),
                bet.createdAt()
        );
    }

    private int winner(int homeScore, int awayScore) {
        if (homeScore > awayScore) {
            return 1;
        }
        if (homeScore < awayScore) {
            return -1;
        }
        return 0;
    }

    private static class Score {
        private final String userId;
        private int points;
        private int exactResults;
        private int correctTrends;
        private final List<BetResponse> bets = new ArrayList<>();

        private Score(String userId) {
            this.userId = userId;
        }
    }
}
