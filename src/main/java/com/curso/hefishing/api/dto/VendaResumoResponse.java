package com.curso.hefishing.api.dto;

import com.curso.hefishing.domain.StatusVenda;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Resumo de uma venda, sem itens")
public record VendaResumoResponse(
        @Schema(description = "Identificador da venda", example = "1")
        Long id,
        @Schema(description = "Identificador do cliente", example = "1")
        Long clienteId,
        @Schema(description = "Nome do cliente", example = "Carlos Almeida")
        String clienteNome,
        @Schema(description = "Identificador do vendedor", example = "1")
        Long vendedorId,
        @Schema(description = "Nome do vendedor", example = "Bruno Lima")
        String vendedorNome,
        @Schema(description = "Data e hora da abertura da venda", example = "2026-11-26T14:30:00")
        LocalDateTime dataVenda,
        @Schema(description = "Situação da venda")
        StatusVenda status
) {
}
