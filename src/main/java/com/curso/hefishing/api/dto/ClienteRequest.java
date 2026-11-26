package com.curso.hefishing.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados para cadastrar um cliente a partir de uma pessoa")
public record ClienteRequest(

        @Schema(description = "Identificador de uma pessoa ativa", example = "1")
        @NotNull(message = "Pessoa é obrigatória")
        @Positive(message = "Identificador da pessoa deve ser positivo")
        Long pessoaId,

        @Schema(description = "Telefone de contato", example = "(51) 99999-0000", nullable = true)
        @Size(max = 30, message = "Telefone deve possuir no máximo 30 caracteres")
        String telefone
) {
}
