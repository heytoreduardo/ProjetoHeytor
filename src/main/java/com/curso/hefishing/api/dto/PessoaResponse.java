package com.curso.hefishing.api.dto;

import com.curso.hefishing.domain.Status;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

@Schema(description = "Pessoa cadastrada")
public record PessoaResponse(
        @Schema(description = "Identificador da pessoa", example = "1")
        Long id,
        @Schema(description = "Nome completo", example = "Carlos Almeida")
        String nome,
        @Schema(description = "E-mail em minúsculas", example = "carlos@example.com")
        String email,
        @Schema(description = "CPF com 11 dígitos, sem pontuação", example = "52998224725")
        String cpf,
        @Schema(description = "Data em que a pessoa foi cadastrada", example = "2026-11-26")
        LocalDate dataCadastro,
        @Schema(description = "Situação da pessoa")
        Status status
) {
}
