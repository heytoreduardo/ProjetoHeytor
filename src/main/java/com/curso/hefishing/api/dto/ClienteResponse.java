package com.curso.hefishing.api.dto;

import com.curso.hefishing.domain.Status;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Cliente cadastrado")
public record ClienteResponse(
        @Schema(description = "Identificador do cliente", example = "1")
        Long id,
        @Schema(description = "Identificador da pessoa", example = "1")
        Long pessoaId,
        @Schema(description = "Nome da pessoa", example = "Carlos Almeida")
        String nome,
        @Schema(description = "E-mail da pessoa", example = "carlos@example.com")
        String email,
        @Schema(description = "Telefone de contato", example = "(51) 99999-0000", nullable = true)
        String telefone,
        @Schema(description = "Situação da pessoa")
        Status status
) {
}
