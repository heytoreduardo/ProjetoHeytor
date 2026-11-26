package com.curso.hefishing.api.dto;

import com.curso.hefishing.domain.FuncaoColaborador;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados para alterar um colaborador, sem pessoa e data de admissão")
public record ColaboradorAtualizacaoRequest(

        @Schema(description = "Matrícula única do colaborador", example = "VEN-001")
        @NotBlank(message = "Matrícula é obrigatória")
        @Size(max = 30, message = "Matrícula deve possuir no máximo 30 caracteres")
        String matricula,

        @Schema(description = "Função exercida na loja", example = "GERENTE")
        @NotNull(message = "Função é obrigatória")
        FuncaoColaborador funcao
) {
}
