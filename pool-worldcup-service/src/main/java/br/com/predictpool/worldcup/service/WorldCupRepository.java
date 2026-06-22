package br.com.predictpool.worldcup.service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Repository;

import br.com.predictpool.worldcup.domain.Match;

@Repository
public class WorldCupRepository {

    private final Map<String, Match> matches = new ConcurrentHashMap<>();

    public List<Match> findAll() {
        return matches.values().stream()
                .filter(match -> match != null && match.id() != null && !match.id().isBlank())
                .sorted(Comparator.comparing(Match::kickoffAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    public Match findById(String id) {
        return matches.get(id);
    }

    public List<Match> saveAll(List<Match> matches) {
        if (matches == null) {
            return findAll();
        }

        matches.stream()
                .filter(match -> match != null && match.id() != null && !match.id().isBlank())
                .forEach(match -> this.matches.put(match.id(), match));
        return findAll();
    }

    public void replaceAll(List<Match> matches) {
        this.matches.clear();
        saveAll(matches);
    }

    public LocalDateTime now() {
        return LocalDateTime.now();
    }
}
