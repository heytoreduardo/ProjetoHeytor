package com.curso.hefishing.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados para cadastrar um grupo de produtos")
public record GrupoProdutoRequest(

        @Schema(

                description = "Nome único do grupo, sem diferenciar maiúsculas",

                example = "Iscas Artificiais"

        )
        @NotBlank(message = "Nome é obrigatório")
        @Size(max = 120, message = "Nome deve possuir no máximo 120 caracteres")
        String nome
) {
}
