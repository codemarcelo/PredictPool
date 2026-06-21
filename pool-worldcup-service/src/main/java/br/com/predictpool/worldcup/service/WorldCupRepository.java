package br.com.predictpool.worldcup.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Repository;

import br.com.predictpool.worldcup.domain.Match;

@Repository
public class WorldCupRepository {

    private final Map<String, Match> matches = new ConcurrentHashMap<>();

    public List<Match> findAll() {
        return matches.values().stream().sorted((a, b) -> a.kickoffAt().compareTo(b.kickoffAt())).toList();
    }

    public Match findById(String id) {
        return matches.get(id);
    }

    public List<Match> saveAll(List<Match> matches) {
        matches.forEach(match -> this.matches.put(match.id(), match));
        return findAll();
    }

    public void replaceWithSeed(List<Match> seedMatches) {
        matches.clear();
        saveAll(seedMatches);
    }

    public LocalDateTime now() {
        return LocalDateTime.now();
    }
}
