package br.com.predictpool.worldcup.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import br.com.predictpool.worldcup.dto.MatchResponse;
import br.com.predictpool.worldcup.dto.MatchStatsResponse;
import br.com.predictpool.worldcup.dto.MatchSyncResponse;
import br.com.predictpool.worldcup.dto.MatchesResponse;
import br.com.predictpool.worldcup.dto.StandingsResponse;
import br.com.predictpool.worldcup.service.WorldCupService;

@RestController
@RequestMapping("/api/world-cups/2026")
public class WorldCupController {

    private final WorldCupService worldCupService;

    public WorldCupController(WorldCupService worldCupService) {
        this.worldCupService = worldCupService;
    }

    @GetMapping
    public Object competition(@RequestAttribute(name = "userId", required = false) String userId) {
        requireUser(userId);
        return new Object() {
            public String competitionId = "fifa-world-cup-2026";
            public String name = "FIFA World Cup 2026";
            public int season = 2026;
            public String phase = "Em andamento";
        };
    }

    @GetMapping("/matches")
    public MatchesResponse matches(@RequestAttribute(name = "userId", required = false) String userId) {
        requireUser(userId);
        return worldCupService.listMatches();
    }

    @GetMapping("/matches/{id}")
    public MatchResponse match(
            @PathVariable String id,
            @RequestAttribute(name = "userId", required = false) String userId
    ) {
        requireUser(userId);
        return worldCupService.getMatch(id);
    }

    @GetMapping("/matches/{id}/bet-eligibility")
    public MatchResponse betEligibility(
            @PathVariable String id,
            @RequestAttribute(name = "userId", required = false) String userId
    ) {
        requireUser(userId);
        return worldCupService.getBetEligibility(id);
    }

    @GetMapping("/standings")
    public StandingsResponse standings(@RequestAttribute(name = "userId", required = false) String userId) {
        requireUser(userId);
        return worldCupService.listStandings();
    }

    @GetMapping("/matches/{id}/stats")
    public MatchStatsResponse matchStats(
            @PathVariable String id,
            @RequestAttribute(name = "userId", required = false) String userId
    ) {
        requireUser(userId);
        return worldCupService.getMatchStats(id);
    }

    @PostMapping("/sync-results")
    public MatchSyncResponse syncResults(@RequestAttribute(name = "userId", required = false) String userId) {
        requireUser(userId);
        return worldCupService.syncResults();
    }

    private void requireUser(String userId) {
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token inválido ou ausente");
        }
    }
}
