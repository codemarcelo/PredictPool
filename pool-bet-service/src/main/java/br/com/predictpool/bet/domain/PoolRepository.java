package br.com.predictpool.bet.domain;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Repository;

@Repository
public class PoolRepository {

    private final Map<String, Pool> pools = new ConcurrentHashMap<>();
    private final Map<String, Bet> bets = new ConcurrentHashMap<>();

    public Pool save(Pool pool) {
        pools.put(pool.id(), pool);
        return pool;
    }

    public List<Pool> findAll() {
        return pools.values().stream().toList();
    }

    public Pool findById(String id) {
        return pools.get(id);
    }

    public Bet save(Bet bet) {
        bets.put(bet.id(), bet);
        return bet;
    }

    public Bet findByPoolAndUserAndMatch(String poolId, String userId, String matchId) {
        return bets.values().stream()
                .filter(bet -> bet.poolId().equals(poolId))
                .filter(bet -> bet.userId().equals(userId))
                .filter(bet -> bet.matchId().equals(matchId))
                .findFirst()
                .orElse(null);
    }

    public List<Bet> findByPool(String poolId) {
        return bets.values().stream()
                .filter(bet -> bet.poolId().equals(poolId))
                .toList();
    }

    public void delete(Bet bet) {
        bets.remove(bet.id());
    }
}
