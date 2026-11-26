package com.curso.hefishing.api.exception;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Map;

@Schema(description = "Representação padronizada de um erro da API")
public record ApiError(
        @Schema(description = "Momento em que o erro ocorreu", example = "2026-11-26T18:30:00Z")
        Instant timestamp,
        @Schema(description = "Código HTTP numérico", example = "400")
        int status,
        @Schema(description = "Nome padronizado do status HTTP", example = "Bad Request")
        String error,
        @Schema(description = "Mensagem do erro", example = "Dados inválidos")
        String message,
        @Schema(description = "Caminho da requisição", example = "/api/produtos")
        String path,
        @Schema(description = "Mensagens de validação separadas por campo")
        Map<String, String> fields
) {
}
