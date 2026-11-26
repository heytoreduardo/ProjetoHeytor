package com.curso.hefishing.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Item de uma venda")
public record ItemVendaResponse(
        @Schema(description = "Identificador do item", example = "1")
        Long id,
        @Schema(description = "Identificador do produto", example = "1")
        Long produtoId,
        @Schema(description = "Descrição do produto", example = "Molinete 3000 Premium")
        String produtoDescricao,
        @Schema(description = "Quantidade vendida", example = "2.000")
        BigDecimal quantidade,
        @Schema(description = "Preço praticado no momento da inclusão", example = "259.90")
        BigDecimal valorUnitario,
        @Schema(description = "Quantidade multiplicada pelo valor unitário", example = "519.80")
        BigDecimal subtotal
) {
}
