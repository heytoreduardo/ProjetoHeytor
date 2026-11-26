package com.curso.hefishing.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Schema(description = "Dados para abrir uma venda")
public record VendaRequest(

        @Schema(description = "Identificador de um cliente existente", example = "1")
        @NotNull(message = "Cliente é obrigatório")
        @Positive(message = "Identificador do cliente deve ser positivo")
        Long clienteId,

        @Schema(description = "Identificador do colaborador que realiza a venda", example = "1")
        @NotNull(message = "Vendedor é obrigatório")
        @Positive(message = "Identificador do vendedor deve ser positivo")
        Long vendedorId
) {
}
