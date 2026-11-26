package com.curso.hefishing.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados para alterar um grupo de produtos")
public record GrupoProdutoAtualizacaoRequest(

        @Schema(

                description = "Novo nome do grupo, único sem diferenciar maiúsculas",

                example = "Iscas Artificiais de Superfície"

        )
        @NotBlank(message = "Nome é obrigatório")
        @Size(max = 120, message = "Nome deve possuir no máximo 120 caracteres")
        String nome
) {
}
