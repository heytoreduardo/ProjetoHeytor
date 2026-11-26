package com.curso.hefishing.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados para alterar um cliente, sem a pessoa")
public record ClienteAtualizacaoRequest(

        @Schema(description = "Telefone de contato", example = "(51) 98888-1111", nullable = true)
        @Size(max = 30, message = "Telefone deve possuir no máximo 30 caracteres")
        String telefone
) {
}
