package br.com.predictpool.bet.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record BetRequest(
        @Min(value = 0, message = "Placar não pode ser negativo")
        @Max(value = 30, message = "Placar máximo permitido é 30")
        int homeScore,

        @Min(value = 0, message = "Placar não pode ser negativo")
        @Max(value = 30, message = "Placar máximo permitido é 30")
        int awayScore
) {
}
