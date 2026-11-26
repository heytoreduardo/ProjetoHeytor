package com.curso.hefishing.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

@Schema(description = "Item a incluir em uma venda aberta")
public record ItemVendaRequest(

        @Schema(description = "Identificador de um produto ativo", example = "1")
        @NotNull(message = "Produto é obrigatório")
        @Positive(message = "Identificador do produto deve ser positivo")
        Long produtoId,

        @Schema(description = "Quantidade vendida", example = "2.000")
        @NotNull(message = "Quantidade é obrigatória")
        @DecimalMin(value = "0.001", message = "Quantidade deve ser maior que zero")
        @Digits(integer = 15, fraction = 3, message = "Quantidade deve possuir até 3 casas decimais")
        BigDecimal quantidade
) {
}
