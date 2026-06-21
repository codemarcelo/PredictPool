package br.com.predictpool.bet.dto;

import java.util.List;

public record PoolSummaryResponse(
        String poolId,
        String poolName,
        int totalBets,
        int finishedMatches,
        int pendingMatches
) {
}
