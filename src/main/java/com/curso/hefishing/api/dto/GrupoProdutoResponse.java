package com.curso.hefishing.api.dto;

import com.curso.hefishing.domain.Status;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Grupo de produtos cadastrado")
public record GrupoProdutoResponse(
        @Schema(description = "Identificador do grupo", example = "1")
        Long id,
        @Schema(description = "Nome do grupo", example = "Iscas Artificiais")
        String nome,
        @Schema(description = "Situação do grupo")
        Status status
) {
}
