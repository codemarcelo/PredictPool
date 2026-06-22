package br.com.predictpool.bet.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import br.com.predictpool.bet.dto.BetRequest;
import br.com.predictpool.bet.dto.BetResponse;
import br.com.predictpool.bet.dto.LeaderboardEntry;
import br.com.predictpool.bet.dto.PoolRequest;
import br.com.predictpool.bet.dto.PoolResponse;
import br.com.predictpool.bet.dto.PoolSummaryResponse;
import br.com.predictpool.bet.service.BetService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/pools")
@Validated
public class PoolController {

    private final BetService betService;

    public PoolController(BetService betService) {
        this.betService = betService;
    }

    @PostMapping
    public PoolResponse createPool(
            @Valid @RequestBody PoolRequest request,
            @RequestAttribute(name = "userId", required = false) String userId
    ) {
        return betService.createPool(request.name(), requireUser(userId));
    }

    @GetMapping
    public List<PoolResponse> listPools(@RequestAttribute(name = "userId", required = false) String userId) {
        return betService.listPools(requireUser(userId));
    }

    @GetMapping("/{id}")
    public PoolResponse getPool(
            @PathVariable String id,
            @RequestAttribute(name = "userId", required = false) String userId
    ) {
        return betService.getPool(id, requireUser(userId));
    }

    @GetMapping("/{id}/summary")
    public PoolSummaryResponse summary(
            @PathVariable String id,
            @RequestAttribute(name = "userId", required = false) String userId
    ) {
        return betService.summary(id, requireUser(userId));
    }

    @GetMapping("/{id}/leaderboard")
    public List<LeaderboardEntry> leaderboard(
            @PathVariable String id,
            @RequestAttribute(name = "userId", required = false) String userId
    ) {
        return betService.leaderboard(id, requireUser(userId));
    }

    @GetMapping("/{id}/bets")
    public List<BetResponse> listBets(
            @PathVariable String id,
            @RequestAttribute(name = "userId", required = false) String userId
    ) {
        return betService.listBets(id, requireUser(userId));
    }

    @PostMapping("/{id}/bets/{matchId}")
    public BetResponse createBet(
            @PathVariable String id,
            @PathVariable String matchId,
            @Valid @RequestBody BetRequest request,
            @RequestAttribute(name = "userId", required = false) String userId
    ) {
        return betService.createBet(id, matchId, request, requireUser(userId));
    }

    @PutMapping("/{id}/bets/{matchId}")
    public BetResponse replaceBet(
            @PathVariable String id,
            @PathVariable String matchId,
            @Valid @RequestBody BetRequest request,
            @RequestAttribute(name = "userId", required = false) String userId
    ) {
        return betService.replaceBet(id, matchId, request, requireUser(userId));
    }

    @DeleteMapping("/{id}/bets/{matchId}")
    public void deleteBet(
            @PathVariable String id,
            @PathVariable String matchId,
            @RequestAttribute(name = "userId", required = false) String userId
    ) {
        betService.deleteBet(id, matchId, requireUser(userId));
    }

    private String requireUser(String userId) {
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token inválido ou ausente");
        }
        return userId;
    }
}
