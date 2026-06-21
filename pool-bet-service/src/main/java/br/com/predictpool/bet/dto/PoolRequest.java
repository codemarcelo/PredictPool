package br.com.predictpool.bet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PoolRequest(
        @NotBlank(message = "Nome do bolão é obrigatório")
        @Size(min = 3, max = 80, message = "Nome deve ter entre 3 e 80 caracteres")
        String name
) {
}
