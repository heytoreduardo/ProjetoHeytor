package com.curso.hefishing.api.dto;

import com.curso.hefishing.domain.FuncaoColaborador;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

@Schema(description = "Colaborador cadastrado")
public record ColaboradorResponse(
        @Schema(description = "Identificador do colaborador", example = "1")
        Long id,
        @Schema(description = "Identificador da pessoa", example = "2")
        Long pessoaId,
        @Schema(description = "Nome da pessoa", example = "Bruno Lima")
        String nome,
        @Schema(description = "Matrícula do colaborador", example = "VEN-001")
        String matricula,
        @Schema(description = "Função exercida na loja")
        FuncaoColaborador funcao,
        @Schema(description = "Data de admissão", example = "2026-11-01")
        LocalDate dataAdmissao
) {
}
