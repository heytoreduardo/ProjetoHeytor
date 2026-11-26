package com.curso.hefishing.api.dto;

import com.curso.hefishing.domain.FuncaoColaborador;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Schema(description = "Dados para cadastrar um colaborador a partir de uma pessoa")
public record ColaboradorRequest(

        @Schema(description = "Identificador de uma pessoa ativa", example = "2")
        @NotNull(message = "Pessoa é obrigatória")
        @Positive(message = "Identificador da pessoa deve ser positivo")
        Long pessoaId,

        @Schema(description = "Matrícula única do colaborador", example = "VEN-001")
        @NotBlank(message = "Matrícula é obrigatória")
        @Size(max = 30, message = "Matrícula deve possuir no máximo 30 caracteres")
        String matricula,

        @Schema(description = "Função exercida na loja", example = "VENDEDOR")
        @NotNull(message = "Função é obrigatória")
        FuncaoColaborador funcao,

        @Schema(description = "Data de admissão", example = "2026-11-01")
        @NotNull(message = "Data de admissão é obrigatória")
        LocalDate dataAdmissao
) {
}
